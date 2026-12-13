package com.raaz.sdk.compiler;

import android.content.Context;
import com.raaz.sdk.engine.LogManager;
import com.raaz.sdk.engine.StorageManager;
import dalvik.system.DexClassLoader;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public class ApkCompilerEngine {

    private static DexClassLoader cachedEcjLoader;
    private static DexClassLoader cachedD8Loader;
    private static DexClassLoader cachedSignerLoader;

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
                + "    <uses-sdk android:minSdkVersion=\"24\" android:targetSdkVersion=\"34\" />\n"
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
                + "        sub.setText(\"Compiled directly on Android via RAAZ SDK v3.1\");\n"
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

    public static synchronized CompileResult compileProject(Context context, File projectDir) {
        long start = System.currentTimeMillis();
        CompileResult res = new CompileResult();
        StringBuilder log = new StringBuilder();

        if (!ToolchainManager.isToolchainReady(context)) {
            res.success = false;
            res.log = "Toolchain v" + ToolchainManager.REQUIRED_VERSION + " not ready! Tap 'Setup Toolchain' first.\n\n"
                    + ToolchainManager.getStatusReport(context);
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
            if (!manifest.exists()) throw new RuntimeException("Missing AndroidManifest.xml");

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
            LogManager.log("COMPILER", "[1/5] aapt2 compile");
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

            // STEP 2: AAPT2 LINK RESOURCES (API 34 matched android.jar)
            log.append("[2/5] aapt2 link...\n");
            LogManager.log("COMPILER", "[2/5] aapt2 link");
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
            lCmd.add("--min-sdk-version");
            lCmd.add("24");
            lCmd.add("--target-sdk-version");
            lCmd.add("34");
            lCmd.add("--auto-add-overlay");
            if (resZip.exists()) {
                lCmd.add("-R");
                lCmd.add(resZip.getAbsolutePath());
            }
            String linkOut = runProcess(lCmd, projectDir);
            if (!resourcesAp.exists()) throw new RuntimeException("aapt2 link failed:\n" + linkOut);

            // Collect optional extra JARs from project/libs/
            List<File> extraJars = new ArrayList<File>();
            if (libsDir.exists()) {
                File[] libFiles = libsDir.listFiles();
                if (libFiles != null) {
                    for (File lf : libFiles) {
                        if (lf.isFile() && lf.getName().toLowerCase().endsWith(".jar")) extraJars.add(lf);
                    }
                }
            }

            // STEP 3: JAVA 8 COMPILATION (In-Process ECJ via DexClassLoader)
            log.append("[3/5] javac (ecj 1.8 in-process)...\n");
            LogManager.log("COMPILER", "[3/5] ecj compile");
            List<String> javaFiles = new ArrayList<String>();
            collectFilesByExt(srcDir, ".java", javaFiles);
            collectFilesByExt(genDir, ".java", javaFiles);
            if (javaFiles.isEmpty()) throw new RuntimeException("No .java files found in src/");

            StringBuilder cpBuilder = new StringBuilder(androidJar.getAbsolutePath());
            for (File jar : extraJars) cpBuilder.append(File.pathSeparator).append(jar.getAbsolutePath());

            List<String> ecjArgs = new ArrayList<String>();
            ecjArgs.add("-source"); ecjArgs.add("1.8");
            ecjArgs.add("-target"); ecjArgs.add("1.8");
            ecjArgs.add("-nowarn");
            ecjArgs.add("-proc:none");
            ecjArgs.add("-bootclasspath"); ecjArgs.add(androidJar.getAbsolutePath());
            ecjArgs.add("-classpath"); ecjArgs.add(cpBuilder.toString());
            ecjArgs.add("-d"); ecjArgs.add(classesDir.getAbsolutePath());
            ecjArgs.addAll(javaFiles);

            runEcjInProcess(context, ecjDex, ecjArgs.toArray(new String[0]));

            List<String> classFiles = new ArrayList<String>();
            collectFilesByExt(classesDir, ".class", classFiles);
            if (classFiles.isEmpty()) throw new RuntimeException("No .class files generated by ECJ.");
            zipDirectory(classesDir, classesJar);

            // STEP 4: DEX COMPILATION (In-Process D8 via DexClassLoader)
            log.append("[4/5] d8 dexing (in-process)...\n");
            LogManager.log("COMPILER", "[4/5] d8 dex");
            List<String> d8Args = new ArrayList<String>();
            d8Args.add("--release");
            d8Args.add("--min-api"); d8Args.add("24");
            d8Args.add("--lib"); d8Args.add(androidJar.getAbsolutePath());
            d8Args.add("--output"); d8Args.add(dexDir.getAbsolutePath());
            d8Args.add(classesJar.getAbsolutePath());
            for (File jar : extraJars) d8Args.add(jar.getAbsolutePath());

            runD8InProcess(context, d8Dex, d8Args.toArray(new String[0]));

            File primaryDex = new File(dexDir, "classes.dex");
            if (!primaryDex.exists()) throw new RuntimeException("D8 did not produce classes.dex");

            // Merge resources.ap_ + classes*.dex with 4-byte aligned STORED resources.arsc
            mergeAlignedApk(resourcesAp, dexDir, unsignedApk);

            // STEP 5: SIGN APK (In-Process ApkSigner V1 + V2 via DexClassLoader)
            log.append("[5/5] apksigner (V1+V2 in-process)...\n");
            LogManager.log("COMPILER", "[5/5] apksigner");
            runApkSignerInProcess(context, signerDex, keyPk8, certPem, unsignedApk, outSignedApk);

            if (!outSignedApk.exists() || outSignedApk.length() < 1000) {
                throw new RuntimeException("Signed APK output was not created.");
            }

            res.success = true;
            res.signedApk = outSignedApk;
            res.durationMs = System.currentTimeMillis() - start;
            log.append("BUILD SUCCESS in ").append(String.format(java.util.Locale.US, "%.2f", res.durationMs / 1000.0)).append("s\n");
            log.append("APK: ").append(outSignedApk.getName())
                    .append(" (").append(StorageManager.formatSize(outSignedApk.length())).append(")");
            res.log = log.toString();
            LogManager.log("COMPILER", "BUILD SUCCESS: " + outSignedApk.getName());
        } catch (Throwable t) {
            Throwable cause = (t instanceof InvocationTargetException && t.getCause() != null) ? t.getCause() : t;
            res.success = false;
            res.durationMs = System.currentTimeMillis() - start;
            log.append("FAILED: ").append(cause.getMessage() != null ? cause.getMessage() : cause.toString());
            res.log = log.toString();
            LogManager.log("COMPILER", "BUILD FAILED: " + cause.getMessage());
        }
        return res;
    }

    private static DexClassLoader loadToolDex(Context context, File dexJar, String cacheName) {
        dexJar.setReadOnly(); // Strict Android 14/15 requirement
        File optDir = new File(context.getApplicationContext().getCodeCacheDir(), cacheName);
        if (!optDir.exists()) optDir.mkdirs();
        return new DexClassLoader(dexJar.getAbsolutePath(), optDir.getAbsolutePath(), null, ApkCompilerEngine.class.getClassLoader());
    }

    private static void runEcjInProcess(Context context, File ecjDex, String[] args) throws Exception {
        if (cachedEcjLoader == null) cachedEcjLoader = loadToolDex(context, ecjDex, "opt_ecj_v31");
        Class<?> mainCls = cachedEcjLoader.loadClass("org.eclipse.jdt.internal.compiler.batch.Main");
        Class<?> progressCls = cachedEcjLoader.loadClass("org.eclipse.jdt.core.compiler.CompilationProgress");
        Method compileMethod = mainCls.getMethod("compile", String[].class, PrintWriter.class, PrintWriter.class, progressCls);

        StringWriter outSw = new StringWriter();
        StringWriter errSw = new StringWriter();
        PrintWriter outPw = new PrintWriter(outSw);
        PrintWriter errPw = new PrintWriter(errSw);

        Boolean ok = (Boolean) compileMethod.invoke(null, args, outPw, errPw, null);
        outPw.flush();
        errPw.flush();
        if (ok == null || !ok.booleanValue()) {
            String details = errSw.toString().trim();
            if (details.isEmpty()) details = outSw.toString().trim();
            throw new RuntimeException("Java compile error:\n" + details);
        }
    }

    private static void runD8InProcess(Context context, File d8Dex, String[] args) throws Exception {
        if (cachedD8Loader == null) cachedD8Loader = loadToolDex(context, d8Dex, "opt_d8_v31");
        Class<?> originCls = cachedD8Loader.loadClass("com.android.tools.r8.origin.Origin");
        Class<?> d8CmdCls = cachedD8Loader.loadClass("com.android.tools.r8.D8Command");
        Class<?> d8Cls = cachedD8Loader.loadClass("com.android.tools.r8.D8");

        Object unknownOrigin = originCls.getMethod("unknown").invoke(null);
        Method parseMethod = d8CmdCls.getMethod("parse", String[].class, originCls);
        Object builder = parseMethod.invoke(null, args, unknownOrigin);
        Object command = builder.getClass().getMethod("build").invoke(builder);
        d8Cls.getMethod("run", d8CmdCls).invoke(null, command);
    }

    private static void runApkSignerInProcess(Context context, File signerDex, File keyPk8, File certPem, File inApk, File outApk) throws Exception {
        if (cachedSignerLoader == null) cachedSignerLoader = loadToolDex(context, signerDex, "opt_signer_v31");

        // Load RSA PrivateKey from PKCS#8 DER
        byte[] keyBytes = readAllBytes(keyPk8);
        PrivateKey privateKey = KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(keyBytes));

        // Load X.509 Certificate from PEM
        FileInputStream certIn = new FileInputStream(certPem);
        X509Certificate cert;
        try {
            cert = (X509Certificate) CertificateFactory.getInstance("X.509").generateCertificate(certIn);
        } finally {
            certIn.close();
        }

        Class<?> scBuilderCls = cachedSignerLoader.loadClass("com.android.apksig.ApkSigner$SignerConfig$Builder");
        Constructor<?> scCtor = scBuilderCls.getConstructor(String.class, PrivateKey.class, List.class);
        Object scBuilder = scCtor.newInstance("RAAZ", privateKey, Collections.singletonList(cert));
        Object signerConfig = scBuilderCls.getMethod("build").invoke(scBuilder);

        Class<?> asBuilderCls = cachedSignerLoader.loadClass("com.android.apksig.ApkSigner$Builder");
        Object asBuilder = asBuilderCls.getConstructor(List.class).newInstance(Collections.singletonList(signerConfig));
        asBuilderCls.getMethod("setInputApk", File.class).invoke(asBuilder, inApk);
        asBuilderCls.getMethod("setOutputApk", File.class).invoke(asBuilder, outApk);
        asBuilderCls.getMethod("setV1SigningEnabled", boolean.class).invoke(asBuilder, true);
        asBuilderCls.getMethod("setV2SigningEnabled", boolean.class).invoke(asBuilder, true);
        asBuilderCls.getMethod("setMinSdkVersion", int.class).invoke(asBuilder, 24);
        Object apkSigner = asBuilderCls.getMethod("build").invoke(asBuilder);
        apkSigner.getClass().getMethod("sign").invoke(apkSigner);
    }

    private static String runProcess(List<String> cmd, File workDir) throws Exception {
        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.directory(workDir);
        pb.redirectErrorStream(true);
        Process p = pb.start();
        BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
        StringBuilder out = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) out.append(line).append("\n");
        int code = p.waitFor();
        if (code != 0) out.append("[exit code ").append(code).append("]");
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
        try { zipDirRec(rootDir, rootDir, zos); } finally { zos.close(); }
    }

    private static void zipDirRec(File rootDir, File current, ZipOutputStream zos) throws IOException {
        File[] files = current.listFiles();
        if (files == null) return;
        byte[] buf = new byte[8192];
        for (File f : files) {
            if (f.isDirectory()) zipDirRec(rootDir, f, zos);
            else {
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

    private static class CountingOutputStream extends FilterOutputStream {
        long count = 0;
        CountingOutputStream(OutputStream out) { super(out); }
        @Override public void write(int b) throws IOException { out.write(b); count++; }
        @Override public void write(byte[] b, int off, int len) throws IOException { out.write(b, off, len); count += len; }
    }

    private static void mergeAlignedApk(File resourcesAp, File dexDir, File outApk) throws IOException {
        CountingOutputStream cos = new CountingOutputStream(new FileOutputStream(outApk));
        ZipOutputStream zos = new ZipOutputStream(cos);
        ZipInputStream zis = new ZipInputStream(new FileInputStream(resourcesAp));
        byte[] buf = new byte[16384];
        try {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.isDirectory()) continue;
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                int r;
                while ((r = zis.read(buf)) != -1) baos.write(buf, 0, r);
                byte[] data = baos.toByteArray();

                ZipEntry outEntry = new ZipEntry(entry.getName());
                if ("resources.arsc".equals(entry.getName()) || entry.getMethod() == ZipEntry.STORED) {
                    zos.flush();
                    int nameLen = entry.getName().getBytes(StandardCharsets.UTF_8).length;
                    long dataStart = cos.count + 30L + nameLen;
                    int pad = (int) ((4L - (dataStart % 4L)) % 4L);
                    if (pad > 0) outEntry.setExtra(new byte[pad]);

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

    private static byte[] readAllBytes(File f) throws IOException {
        FileInputStream fis = new FileInputStream(f);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192]; int r;
        try { while ((r = fis.read(buf)) != -1) baos.write(buf, 0, r); }
        finally { fis.close(); }
        return baos.toByteArray();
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
