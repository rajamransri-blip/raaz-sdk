package com.raaz.sdk.compiler;

import android.content.Context;
import android.os.Build;
import com.raaz.sdk.RaazConfig;
import com.raaz.sdk.engine.LogManager;
import com.raaz.sdk.engine.StorageManager;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class ToolchainManager {
    public static volatile String STATUS = "Not Installed";
    public static volatile boolean IS_DOWNLOADING = false;

    public static File getAapt2Executable(Context context) {
        // Primary: nativeLibraryDir/libaapt2.so (works on Android 10-15 SELinux!)
        String nativeDir = context.getApplicationInfo().nativeLibraryDir;
        if (nativeDir != null) {
            File libAapt2 = new File(nativeDir, "libaapt2.so");
            if (libAapt2.exists() && libAapt2.length() > 100000) {
                return libAapt2;
            }
        }
        // Fallback: downloaded toolchain dir (Android <10 or custom)
        File dir = StorageManager.getToolchainDir(context);
        String abi = (Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0) ? Build.SUPPORTED_ABIS[0] : "arm64-v8a";
        File f = new File(dir, abi.contains("64") ? "aapt2-arm64-v8a" : "aapt2-armeabi-v7a");
        if (f.exists()) {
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

    public static boolean isToolchainReady(Context context) {
        File aapt2 = getAapt2Executable(context);
        return aapt2 != null && aapt2.exists()
                && getEcjDex(context).exists()
                && getD8Dex(context).exists()
                && getApkSignerDex(context).exists()
                && getAndroidJar(context).exists()
                && getSigningKeyPk8(context).exists()
                && getSigningCertPem(context).exists();
    }

    public static String getStatusReport(Context context) {
        File aapt2 = getAapt2Executable(context);
        return "Compiler Toolchain Status\n\n"
                + "aapt2 (Native): " + (aapt2 != null ? "READY (" + aapt2.getName() + ")" : "MISSING") + "\n"
                + "javac (ECJ DEX): " + (getEcjDex(context).exists() ? "READY" : "NOT DOWNLOADED") + "\n"
                + "d8 (DEX Compiler): " + (getD8Dex(context).exists() ? "READY" : "NOT DOWNLOADED") + "\n"
                + "apksigner (V1+V2): " + (getApkSignerDex(context).exists() ? "READY" : "NOT DOWNLOADED") + "\n"
                + "android.jar: " + (getAndroidJar(context).exists() ? "READY (" + StorageManager.formatSize(getAndroidJar(context).length()) + ")" : "NOT DOWNLOADED") + "\n"
                + "Signing Keys: " + (getSigningKeyPk8(context).exists() ? "READY" : "NOT DOWNLOADED") + "\n"
                + "State: " + (isToolchainReady(context) ? "READY TO COMPILE APKs!" : STATUS);
    }

    public static String downloadAndInstallToolchain(Context context, String customUrl) {
        if (IS_DOWNLOADING) return "Toolchain download already in progress...";
        IS_DOWNLOADING = true;
        STATUS = "Downloading toolchain...";
        HttpURLConnection conn = null;
        File zipFile = null;
        try {
            RaazConfig cfg = RaazConfig.load(context);
            String urlStr = (customUrl != null && !customUrl.trim().isEmpty())
                    ? customUrl.trim() : cfg.toolchainZipUrl;
            if (urlStr == null || urlStr.isEmpty()) {
                STATUS = "Missing URL";
                return "Toolchain URL not set. Use:\n/setup_compiler https://.../raaz-toolchain.zip";
            }

            LogManager.log("COMPILER", "Downloading toolchain from: " + urlStr);
            File tcDir = StorageManager.getToolchainDir(context);
            zipFile = new File(tcDir, "raaz-toolchain.zip");

            conn = (HttpURLConnection) new URL(urlStr).openConnection();
            conn.setInstanceFollowRedirects(true);
            conn.setConnectTimeout(20000);
            conn.setReadTimeout(120000);
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) {
                STATUS = "HTTP " + code;
                return "Download failed (HTTP " + code + "). Make sure repo/release v3.0.0 is accessible or pass direct URL.";
            }

            InputStream in = conn.getInputStream();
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
            LogManager.log("COMPILER", "Downloaded toolchain zip (" + StorageManager.formatSize(total) + "), extracting...");
            STATUS = "Extracting...";

            // Extract all files cleanly & set read-only on DEX jars for Android 14/15 safety
            ZipInputStream zis = new ZipInputStream(new FileInputStream(zipFile));
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.isDirectory()) continue;
                String name = new File(entry.getName()).getName();
                File out = new File(tcDir, name);
                if (out.exists()) {
                    out.setWritable(true);
                    out.delete();
                }
                FileOutputStream outFos = new FileOutputStream(out);
                int r;
                while ((r = zis.read(buf)) != -1) outFos.write(buf, 0, r);
                outFos.flush();
                outFos.close();

                if (name.endsWith("-dex.jar")) {
                    out.setReadOnly();
                } else if (name.startsWith("aapt2-")) {
                    out.setExecutable(true, false);
                }
                zis.closeEntry();
            }
            zis.close();
            zipFile.delete();

            STATUS = isToolchainReady(context) ? "Ready" : "Incomplete";
            LogManager.log("COMPILER", "Toolchain setup complete: " + STATUS);
            return "Toolchain Installed Successfully!\n\n" + getStatusReport(context);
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
