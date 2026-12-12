package com.raaz.sdk.compiler;

import android.content.Context;
import com.raaz.sdk.engine.LogManager;
import com.raaz.sdk.engine.StorageManager;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public class ApkCompilerEngine {

    public static class CompileResult {
        public boolean success;
        public File signedApk;
        public String log;
        public long durationMs;
    }

    public static File createTemplateProject(Context context, String appName, String pkgName) throws IOException {
        String safeName = StorageManager.sanitizeFileName(appName).replace(" ", "");
        if (safeName.isEmpty()) safeName = "RaazApp";
        String cleanPkg = (pkgName == null || !pkgName.contains(".")) ? "com.raaz." + safeName.toLowerCase() : pkgName.trim().toLowerCase();

        File projectDir = new File(StorageManager.getProjectsDir(context), safeName);
        File resValues = new File(projectDir, "res/values");
        File srcPkgDir = new File(projectDir, "src/" + cleanPkg.replace('.', '/'));
        File libsDir = new File(projectDir, "libs");
        resValues.mkdirs();
        srcPkgDir.mkdirs();
        libsDir.mkdirs();

        String manifest = "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n"
                + "<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\"\n"
                + "    package=\"" + cleanPkg + "\"\n"
                + "    android:versionCode=\"1\"\n"
                + "    android:versionName=\"1.0\">\n"
                + "    <uses-sdk android:minSdkVersion=\"24\" android:targetSdkVersion=\"28\" />\n"
                + "    <uses-permission android:name=\"android.permission.INTERNET\" />\n"
                + "    <application android:label=\"@string/app_name\"\n"
                + "        android:theme=\"@android:style/Theme.Material.NoActionBar\">\n"
                + "        <activity android:name=\".MainActivity\" android:exported=\"true\">\n"
                + "            <intent-filter>\n"
                + "                <action android:name=\"android.intent.action.MAIN\" />\n"
                + "                <category android:name=\"android.intent.category.LAUNCHER\" />\n"
                + "            </intent-filter>\n"
                + "        </activity>\n"
                + "    </application>\n"
                + "</manifest>\n";

        String stringsXml = "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n"
                + "<resources>\n"
                + "    <string name=\"app_name\">" + appName + "</string>\n"
                + "</resources>\n";

        String mainActivity = "package " + cleanPkg + ";\n\n"
                + "import android.app.Activity;\n"
                + "import android.graphics.Color;\n"
                + "import android.graphics.Typeface;\n"
                + "import android.os.Bundle;\n"
                + "import android.view.Gravity;\n"
                + "import android.widget.LinearLayout;\n"
                + "import android.widget.TextView;\n\n"
                + "public class MainActivity extends Activity {\n"
                + "    @Override\n"
                + "    protected void onCreate(Bundle savedInstanceState) {\n"
                + "        super.onCreate(savedInstanceState);\n"
                + "        LinearLayout root = new LinearLayout(this);\n"
                + "        root.setOrientation(LinearLayout.VERTICAL);\n"
                + "        root.setGravity(Gravity.CENTER);\n"
                + "        root.setBackgroundColor(Color.parseColor(\"#0B061A\"));\n"
                + "        root.setPadding(48, 48, 48, 48);\n\n"
                + "        TextView title = new TextView(this);\n"
                + "        title.setText(\"" + appName + "\");\n"
                + "        title.setTextColor(Color.parseColor(\"#38BDF8\"));\n"
                + "        title.setTextSize(28);\n"
                + "        title.setTypeface(null, Typeface.BOLD);\n"
                + "        title.setGravity(Gravity.CENTER);\n"
                + "        root.addView(title);\n\n"
                + "        TextView sub = new TextView(this);\n"
                + "        sub.setText(\"Compiled directly on Android via RAAZ SDK\\n(aapt2 + ecj + d8 + apksigner)\");\n"
                + "        sub.setTextColor(Color.parseColor(\"#4ADE80\"));\n"
                + "        sub.setTextSize(15);\n"
                + "        sub.setGravity(Gravity.CENTER);\n"
                + "        sub.setPadding(0, 24, 0, 0);\n"
                + "        root.addView(sub);\n"
                + "        setContentView(root);\n"
                + "    }\n"
                + "}\n";

        writeText(new File(projectDir, "AndroidManifest.xml"), manifest);
        writeText(new File(resValues, "strings.xml"), stringsXml);
        writeText(new File(srcPkgDir, "MainActivity.java"), mainActivity);
        LogManager.log("COMPILER", "Created template project: " + projectDir.getName());
        return projectDir;
    }

    public static CompileResult compileProject(Context context, File projectDir) {
        long start = System.currentTimeMillis();
        CompileResult res = new CompileResult();
        StringBuilder log = new StringBuilder();

        if (!ToolchainManager.isToolchainReady(context)) {
            res.success = false;
            res.log = "Toolchain not ready! Run /setup_compiler first.\n\n" + ToolchainManager.getStatusReport(context);
            return res;
        }
        if (projectDir == null || !projectDir.exists()) {
            res.success = false;
            res.log = "Project folder not found.";
            return res;
        }

        try {
            File aapt2 = ToolchainManager.getAapt2Executable(context);
            File ecjDex = ToolchainManager.getEcjDex(context);
            File d8Dex = ToolchainManager.getD8Dex(context);
            File signerDex = ToolchainManager.getApkSignerDex(context);
            File androidJar = ToolchainManager.getAndroidJar(context);
            File keyPk8 = ToolchainManager.getSigningKeyPk8(context);
            File certPem = ToolchainManager.getSigningCertPem(context);

            File manifest = new File(projectDir, "AndroidManifest.xml");
            File resDir = new File(projectDir, "res");
            File srcDir = new File(projectDir, "src");
            File libsDir = new File(projectDir, "libs");

            if (!manifest.exists()) {
                res.success = false;
                res.log = "Missing AndroidManifest.xml in " + projectDir.getName();
                return res;
            }

            File buildDir = new File(projectDir, "build");
            deleteRecursive(buildDir);
            File genDir = new File(buildDir, "gen");
            File classesDir = new File(buildDir, "classes");
            File dexDir = new File(buildDir, "dex");
            genDir.mkdirs();
            classesDir.mkdirs();
            dexDir.mkdirs();

            File resZip = new File(buildDir, "res.zip");
            File resourcesAp = new File(buildDir, "resources.ap_");
            File classesJar = new File(buildDir, "classes.jar");
            File unsignedApk = new File(buildDir, "unsigned.apk");
            File outSignedApk = new File(StorageManager.getUpdatesDir(context),
                    StorageManager.sanitizeFileName(projectDir.getName()) + "-signed.apk");

            // STEP 1: AAPT2 COMPILE RESOURCES
            log.append("[1/5] aapt2 compile...\n");
            LogManager.log("COMPILER", "Step 1: aapt2 compile");
            if (resDir.exists() && resDir.list() != null && resDir.list().length > 0) {
                List<String> cCmd = new ArrayList<String>();
                cCmd.add(aapt2.getAbsolutePath());
                cCmd.add("compile");
                cCmd.add("--dir");
                cCmd.add(resDir.getAbsolutePath());
                cCmd.add("-o");
                cCmd.add(resZip.getAbsolutePath());
                String out = runProcess(cCmd, projectDir);
                if (!resZip.exists()) throw new RuntimeException("aapt2 compile failed:\n" + out);
            }

            // STEP 2: AAPT2 LINK RESOURCES + GENERATE R.java
            log.append("[2/5] aapt2 link...\n");
            LogManager.log("COMPILER", "Step 2: aapt2 link");
            List<String> lCmd = new ArrayList<String>();
            lCmd.add(aapt2.getAbsolutePath());
            lCmd.add("link");
            lCmd.add("-o");
            lCmd.add(resourcesAp.getAbsolutePath());
            lCmd.add("-I");
            lCmd.add(androidJar.getAbsolutePath());
            lCmd.add("--manifest");
            lCmd.add(manifest.getAbsolutePath());
            lCmd.add("--java");
            lCmd.add(genDir.getAbsolutePath());
            lCmd.add("--auto-add-overlay");
            if (resZip.exists()) {
                lCmd.add("-R");
                lCmd.add(resZip.getAbsolutePath());
            }
            String linkOut = runProcess(lCmd, projectDir);
            if (!resourcesAp.exists()) throw new RuntimeException("aapt2 link failed:\n" + linkOut);

            // Collect extra JARs in project/libs/
            List<File> extraJars = new ArrayList<File>();
            if (libsDir.exists()) {
                File[] libFiles = libsDir.listFiles();
                if (libFiles != null) {
                    for (File lf : libFiles) {
                        if (lf.isFile() && lf.getName().toLowerCase().endsWith(".jar")) {
                            extraJars.add(lf);
                        }
                    }
                }
            }

            // STEP 3: JAVA COMPILATION (ECJ via dalvikvm)
            log.append("[3/5] javac (ecj 1.8)...\n");
            LogManager.log("COMPILER", "Step 3: ecj compile");
            List<String> javaFiles = new ArrayList<String>();
            collectFilesByExt(srcDir, ".java", javaFiles);
            collectFilesByExt(genDir, ".java", javaFiles);
            if (javaFiles.isEmpty()) throw new RuntimeException("No .java files found in src/");

            StringBuilder cpBuilder = new StringBuilder(androidJar.getAbsolutePath());
            for (File jar : extraJars) {
                cpBuilder.append(File.pathSeparator).append(jar.getAbsolutePath());
            }

            List<String> jCmd = new ArrayList<String>();
            jCmd.add("/system/bin/dalvikvm");
            jCmd.add("-Xmx512m");
            jCmd.add("-cp");
            jCmd.add(ecjDex.getAbsolutePath());
            jCmd.add("org.eclipse.jdt.internal.compiler.batch.Main");
            jCmd.add("-source");
            jCmd.add("1.8");
            jCmd.add("-target");
            jCmd.add("1.8");
            jCmd.add("-nowarn");
            jCmd.add("-proc:none");
            jCmd.add("-bootclasspath");
            jCmd.add(androidJar.getAbsolutePath());
            jCmd.add("-classpath");
            jCmd.add(cpBuilder.toString());
            jCmd.add("-d");
            jCmd.add(classesDir.getAbsolutePath());
            jCmd.addAll(javaFiles);

            String ecjOut = runProcess(jCmd, projectDir);
            List<String> classFiles = new ArrayList<String>();
            collectFilesByExt(classesDir, ".class", classFiles);
            if (classFiles.isEmpty()) throw new RuntimeException("Java compile failed:\n" + ecjOut);

            // Package compiled .class files into classes.jar for clean D8 input
            zipDirectory(classesDir, classesJar);

            // STEP 4: DEX COMPILATION (D8 via dalvikvm)
            log.append("[4/5] d8 dexing...\n");
            LogManager.log("COMPILER", "Step 4: d8 dex");
            List<String> dCmd = new ArrayList<String>();
            dCmd.add("/system/bin/dalvikvm");
            dCmd.add("-Xmx512m");
            dCmd.add("-cp");
            dCmd.add(d8Dex.getAbsolutePath());
            dCmd.add("com.android.tools.r8.D8");
            dCmd.add("--release");
            dCmd.add("--min-api");
            dCmd.add("24");
            dCmd.add("--lib");
            dCmd.add(androidJar.getAbsolutePath());
            dCmd.add("--output");
            dCmd.add(dexDir.getAbsolutePath());
            dCmd.add(classesJar.getAbsolutePath());
            for (File jar : extraJars) {
                dCmd.add(jar.getAbsolutePath());
            }
            String d8Out = runProcess(dCmd, projectDir);
            File primaryDex = new File(dexDir, "classes.dex");
            if (!primaryDex.exists()) throw new RuntimeException("D8 dexing failed:\n" + d8Out);

            // Package resources.ap_ + classes*.dex -> unsigned.apk
            mergeApk(resourcesAp, dexDir, unsignedApk);

            // STEP 5: SIGN APK (apksigner via dalvikvm)
            log.append("[5/5] apksigner (V1+V2)...\n");
            LogManager.log("COMPILER", "Step 5: apksigner");
            List<String> sCmd = new ArrayList<String>();
            sCmd.add("/system/bin/dalvikvm");
            sCmd.add("-Xmx256m");
            sCmd.add("-cp");
            sCmd.add(signerDex.getAbsolutePath());
            sCmd.add("com.android.apksigner.ApkSignerTool");
            sCmd.add("sign");
            sCmd.add("--key");
            sCmd.add(keyPk8.getAbsolutePath());
            sCmd.add("--cert");
            sCmd.add(certPem.getAbsolutePath());
            sCmd.add("--v1-signing-enabled");
            sCmd.add("true");
            sCmd.add("--v2-signing-enabled");
            sCmd.add("true");
            sCmd.add("--min-sdk-version");
            sCmd.add("24");
            sCmd.add("--out");
            sCmd.add(outSignedApk.getAbsolutePath());
            sCmd.add(unsignedApk.getAbsolutePath());
            String signOut = runProcess(sCmd, projectDir);
            if (!outSignedApk.exists() || outSignedApk.length() < 1000) {
                throw new RuntimeException("apksigner failed:\n" + signOut);
            }

            res.success = true;
            res.signedApk = outSignedApk;
            res.durationMs = System.currentTimeMillis() - start;
            log.append("BUILD SUCCESS in ").append(res.durationMs / 1000.0).append("s\n");
            log.append("APK: ").append(outSignedApk.getName())
                    .append(" (").append(StorageManager.formatSize(outSignedApk.length())).append(")");
            res.log = log.toString();
            LogManager.log("COMPILER", "BUILD SUCCESS: " + outSignedApk.getName());
        } catch (Exception e) {
            res.success = false;
            res.durationMs = System.currentTimeMillis() - start;
            log.append("FAILED: ").append(e.getMessage());
            res.log = log.toString();
            LogManager.log("COMPILER", "BUILD FAILED: " + e.getMessage());
        }
        return res;
    }

    private static String runProcess(List<String> cmd, File workDir) throws Exception {
        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.directory(workDir);
        pb.redirectErrorStream(true);
        Process p = pb.start();
        BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
        StringBuilder out = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) {
            out.append(line).append("\n");
        }
        int code = p.waitFor();
        if (code != 0) {
            out.append("[exit code ").append(code).append("]");
        }
        return out.toString().trim();
    }

    private static void collectFilesByExt(File dir, String ext, List<String> out) {
        if (dir == null || !dir.exists()) return;
        File[] list = dir.listFiles();
        if (list == null) return;
        for (File f : list) {
            if (f.isDirectory()) collectFilesByExt(f, ext, out);
            else if (f.getName().endsWith(ext)) out.add(f.getAbsolutePath());
        }
    }

    private static void zipDirectory(File rootDir, File outZip) throws IOException {
        ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(outZip));
        try {
            zipDirRec(rootDir, rootDir, zos);
        } finally {
            zos.close();
        }
    }

    private static void zipDirRec(File rootDir, File current, ZipOutputStream zos) throws IOException {
        File[] files = current.listFiles();
        if (files == null) return;
        byte[] buf = new byte[8192];
        for (File f : files) {
            if (f.isDirectory()) {
                zipDirRec(rootDir, f, zos);
            } else {
                String rel = f.getAbsolutePath().substring(rootDir.getAbsolutePath().length() + 1).replace("\\", "/");
                zos.putNextEntry(new ZipEntry(rel));
                FileInputStream fis = new FileInputStream(f);
                int r;
                while ((r = fis.read(buf)) != -1) zos.write(buf, 0, r);
                fis.close();
                zos.closeEntry();
            }
        }
    }

    private static void mergeApk(File resourcesAp, File dexDir, File outApk) throws IOException {
        ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(outApk));
        ZipInputStream zis = new ZipInputStream(new FileInputStream(resourcesAp));
        byte[] buf = new byte[16384];
        try {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.isDirectory()) continue;
                java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                int r;
                while ((r = zis.read(buf)) != -1) baos.write(buf, 0, r);
                byte[] data = baos.toByteArray();

                ZipEntry outEntry = new ZipEntry(entry.getName());
                if ("resources.arsc".equals(entry.getName()) || entry.getMethod() == ZipEntry.STORED) {
                    outEntry.setMethod(ZipEntry.STORED);
                    outEntry.setSize(data.length);
                    outEntry.setCompressedSize(data.length);
                    CRC32 crc = new CRC32();
                    crc.update(data);
                    outEntry.setCrc(crc.getValue());
                }
                zos.putNextEntry(outEntry);
                zos.write(data);
                zos.closeEntry();
                zis.closeEntry();
            }

            File[] dexFiles = dexDir.listFiles();
            if (dexFiles != null) {
                for (File df : dexFiles) {
                    if (df.isFile() && df.getName().endsWith(".dex")) {
                        zos.putNextEntry(new ZipEntry(df.getName()));
                        FileInputStream fis = new FileInputStream(df);
                        int r;
                        while ((r = fis.read(buf)) != -1) zos.write(buf, 0, r);
                        fis.close();
                        zos.closeEntry();
                    }
                }
            }
        } finally {
            zis.close();
            zos.close();
        }
    }

    private static void writeText(File file, String content) throws IOException {
        FileOutputStream fos = new FileOutputStream(file);
        fos.write(content.getBytes(StandardCharsets.UTF_8));
        fos.close();
    }

    private static void deleteRecursive(File f) {
        if (f == null || !f.exists()) return;
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) for (File k : kids) deleteRecursive(k);
        }
        f.delete();
    }
}
