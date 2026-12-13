package com.raaz.sdk.compiler;

import android.content.Context;
import android.os.Build;
import com.raaz.sdk.RaazConfig;
import com.raaz.sdk.engine.LogManager;
import com.raaz.sdk.engine.StorageManager;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class ToolchainManager {
    public static final String REQUIRED_VERSION = "3.1.0";
    public static volatile String STATUS = "Not Installed";
    public static volatile boolean IS_DOWNLOADING = false;

    public static File getAapt2Executable(Context context) {
        String nativeDir = context.getApplicationInfo().nativeLibraryDir;
        if (nativeDir != null) {
            File libAapt2 = new File(nativeDir, "libaapt2.so");
            if (libAapt2.exists() && libAapt2.length() > 100000) {
                return libAapt2;
            }
        }
        File dir = StorageManager.getToolchainDir(context);
        String abi = (Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0) ? Build.SUPPORTED_ABIS[0] : "arm64-v8a";
        File f = new File(dir, abi.contains("64") ? "aapt2-arm64-v8a" : "aapt2-armeabi-v7a");
        if (f.exists() && f.length() > 100000) {
            f.setExecutable(true, false);
            return f;
        }
        return null;
    }

    public static File getEcjDex(Context context) { return new File(StorageManager.getToolchainDir(context), "ecj-dex.jar"); }
    public static File getD8Dex(Context context) { return new File(StorageManager.getToolchainDir(context), "d8-dex.jar"); }
    public static File getApkSignerDex(Context context) { return new File(StorageManager.getToolchainDir(context), "apksigner-dex.jar"); }
    public static File getAndroidJar(Context context) { return new File(StorageManager.getToolchainDir(context), "android.jar"); }
    public static File getSigningKeyPk8(Context context) { return new File(StorageManager.getToolchainDir(context), "raaz-key.pk8"); }
    public static File getSigningCertPem(Context context) { return new File(StorageManager.getToolchainDir(context), "raaz-cert.x509.pem"); }
    public static File getVersionFile(Context context) { return new File(StorageManager.getToolchainDir(context), "toolchain_version.txt"); }

    public static String getInstalledVersion(Context context) {
        File vf = getVersionFile(context);
        if (!vf.exists()) return "old/none";
        try {
            BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(vf)));
            String line = br.readLine();
            br.close();
            return line != null ? line.trim() : "unknown";
        } catch (Exception e) { return "unknown"; }
    }

    public static boolean isToolchainReady(Context context) {
        File aapt2 = getAapt2Executable(context);
        File androidJar = getAndroidJar(context);
        return REQUIRED_VERSION.equals(getInstalledVersion(context))
                && aapt2 != null && aapt2.isFile() && aapt2.canRead()
                && getEcjDex(context).isFile() && getEcjDex(context).length() > 200000
                && getD8Dex(context).isFile() && getD8Dex(context).length() > 500000
                && getApkSignerDex(context).isFile() && getApkSignerDex(context).length() > 100000
                && androidJar.isFile() && androidJar.canRead() && androidJar.length() > 5000000
                && getSigningKeyPk8(context).isFile() && getSigningKeyPk8(context).length() > 100
                && getSigningCertPem(context).isFile() && getSigningCertPem(context).length() > 100;
    }

    public static String getStatusReport(Context context) {
        File aapt2 = getAapt2Executable(context);
        String instVer = getInstalledVersion(context);
        return "Compiler Toolchain Status (Need v" + REQUIRED_VERSION + ")\n\n"
                + "Installed Ver: " + instVer + "\n"
                + "aapt2 (Native): " + (aapt2 != null ? "READY (" + aapt2.getName() + ")" : "MISSING") + "\n"
                + "android.jar (API 34): " + (getAndroidJar(context).length() > 5000000 ? "READY (" + StorageManager.formatSize(getAndroidJar(context).length()) + ")" : "MISSING") + "\n"
                + "javac (ECJ DEX): " + (getEcjDex(context).length() > 200000 ? "READY" : "MISSING") + "\n"
                + "d8 (DEX Compiler): " + (getD8Dex(context).length() > 500000 ? "READY" : "MISSING") + "\n"
                + "apksigner (V1+V2): " + (getApkSignerDex(context).length() > 100000 ? "READY" : "MISSING") + "\n"
                + "Signing Keys: " + (getSigningKeyPk8(context).length() > 100 ? "READY" : "MISSING") + "\n"
                + "State: " + (isToolchainReady(context) ? "READY TO COMPILE APKs!" : "Tap Download/Setup Toolchain");
    }

    /** Installs the APK-bundled compiler without network access when available. */
    public static String ensureBundledToolchain(Context context) {
        if (isToolchainReady(context)) return "Offline compiler ready";
        return downloadAndInstallToolchain(context, "");
    }

    public static String downloadAndInstallToolchain(Context context, String customUrl) {
        if (IS_DOWNLOADING) return "Toolchain download already in progress...";
        IS_DOWNLOADING = true;
        STATUS = "Downloading v" + REQUIRED_VERSION + "...";
        HttpURLConnection conn = null;
        File zipFile = null;
        try {
            RaazConfig cfg = RaazConfig.load(context);
            File tcDir = StorageManager.getToolchainDir(context);
            InputStream in = null;
            boolean bundled = false;

            // The Studio APK bundles the verified toolchain so builds work offline.
            if (customUrl == null || customUrl.trim().isEmpty()) {
                try {
                    in = context.getAssets().open("raaz-toolchain.zip");
                    bundled = true;
                    LogManager.log("COMPILER", "Installing bundled offline toolchain v" + REQUIRED_VERSION);
                } catch (Exception ignored) {
                    // Older APKs may not contain the asset; use the configured URL below.
                }
            }

            String urlStr = (customUrl != null && !customUrl.trim().isEmpty())
                    ? customUrl.trim() : cfg.toolchainZipUrl;
            if (in == null) {
                if (urlStr == null || urlStr.isEmpty()) {
                    STATUS = "Missing URL";
                    return "Toolchain URL not set and no bundled offline toolchain is present.";
                }
                LogManager.log("COMPILER", "Downloading v" + REQUIRED_VERSION + " toolchain: " + urlStr);
                conn = (HttpURLConnection) new URL(urlStr).openConnection();
                conn.setInstanceFollowRedirects(true);
                conn.setConnectTimeout(20000);
                conn.setReadTimeout(120000);
                int code = conn.getResponseCode();
                if (code < 200 || code >= 300) {
                    STATUS = "HTTP " + code;
                    return "Download failed (HTTP " + code + "). Check Release v" + REQUIRED_VERSION + " is public or pass direct URL.";
                }
                in = conn.getInputStream();
            }

            // Preserve a working installation until the new archive is fully received.
            zipFile = new File(tcDir, "raaz-toolchain.zip");
            FileOutputStream fos = new FileOutputStream(zipFile);
            byte[] buf = new byte[32768];
            int len;
            long total = 0;
            while ((len = in.read(buf)) != -1) {
                fos.write(buf, 0, len);
                total += len;
            }
            fos.flush();
            fos.close();
            in.close();
            LogManager.log("COMPILER", (bundled ? "Bundled toolchain" : "Downloaded toolchain") + " (" + StorageManager.formatSize(total) + "), extracting...");
            STATUS = "Extracting...";

            ZipInputStream zis = new ZipInputStream(new FileInputStream(zipFile));
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.isDirectory()) continue;
                String name = new File(entry.getName()).getName();
                File out = new File(tcDir, name);
                if (out.exists()) { out.setWritable(true); out.delete(); }
                FileOutputStream outFos = new FileOutputStream(out);
                int r;
                while ((r = zis.read(buf)) != -1) outFos.write(buf, 0, r);
                outFos.flush();
                outFos.close();

                out.setReadable(true, false);
                if (name.endsWith("-dex.jar")) {
                    out.setReadOnly(); // Required by Android 14/15 DexClassLoader
                } else if (name.startsWith("aapt2-")) {
                    out.setExecutable(true, false);
                }
                zis.closeEntry();
            }
            zis.close();
            zipFile.delete();

            STATUS = isToolchainReady(context) ? "Ready (v" + REQUIRED_VERSION + ")" : "Incomplete";
            LogManager.log("COMPILER", "Toolchain setup finished: " + STATUS);
            return "Toolchain v" + REQUIRED_VERSION + " Installed!\n\n" + getStatusReport(context);
        } catch (Exception e) {
            STATUS = "Error: " + e.getMessage();
            LogManager.log("COMPILER", "Toolchain error: " + e.getMessage());
            return "Toolchain Setup Failed: " + e.getMessage();
        } finally {
            if (conn != null) conn.disconnect();
            if (zipFile != null && zipFile.exists()) zipFile.delete();
            IS_DOWNLOADING = false;
        }
    }
}
