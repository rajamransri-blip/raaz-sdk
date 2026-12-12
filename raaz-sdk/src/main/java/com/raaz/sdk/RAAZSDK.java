package com.raaz.sdk;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import com.raaz.sdk.compiler.ApkCompilerEngine;
import com.raaz.sdk.compiler.ToolchainManager;
import com.raaz.sdk.engine.ConfigEngine;
import com.raaz.sdk.engine.LogManager;
import com.raaz.sdk.engine.MediaManager;
import com.raaz.sdk.engine.NetworkManager;
import com.raaz.sdk.engine.StorageManager;
import com.raaz.sdk.service.ServiceEngine;
import com.raaz.sdk.telegram.TelegramClient;
import java.io.File;
import java.util.List;

public class RAAZSDK {
    public static final String VERSION = "3.0.0";
    private static Context appContext;

    public static void initialize(Context context) {
        appContext = context.getApplicationContext();
        StorageManager.getRootDir(appContext);
        RaazConfig.load(appContext).save(appContext);
        LogManager.log("SDK", "RAAZ Always-On SDK v" + VERSION + " initialized");
    }

    public static void initialize(Context context, RaazConfig config) {
        appContext = context.getApplicationContext();
        StorageManager.getRootDir(appContext);
        if (config != null) config.save(appContext);
    }

    public static void start(Context context) {
        Context ctx = context.getApplicationContext();
        appContext = ctx;
        Intent intent = new Intent(ctx, ServiceEngine.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ctx.startForegroundService(intent);
        else ctx.startService(intent);
    }

    public static void stop(Context context) {
        context.getApplicationContext().stopService(new Intent(context.getApplicationContext(), ServiceEngine.class));
    }

    public static void restart(Context context) { stop(context); start(context); }

    // On-Device APK Compiler Public API
    public static boolean isCompilerReady(Context context) { return ToolchainManager.isToolchainReady(context); }
    public static String setupCompiler(Context context, String optionalZipUrl) { return ToolchainManager.downloadAndInstallToolchain(context, optionalZipUrl); }
    public static ApkCompilerEngine.CompileResult compileProject(Context context, File projectDir) { return ApkCompilerEngine.compileProject(context, projectDir); }

    public static ApkCompilerEngine.CompileResult createAndCompileQuickApp(Context context, String appName, String pkgName) {
        try {
            File dir = ApkCompilerEngine.createTemplateProject(context, appName, pkgName);
            return ApkCompilerEngine.compileProject(context, dir);
        } catch (Exception e) {
            ApkCompilerEngine.CompileResult r = new ApkCompilerEngine.CompileResult();
            r.success = false;
            r.log = "Error: " + e.getMessage();
            return r;
        }
    }

    public static void playVideo(Context context, String urlOrPath, String title) { MediaManager.openMedia(context, "video", urlOrPath, title, ""); }
    public static void showImage(Context context, String urlOrPath, String title) { MediaManager.openMedia(context, "image", urlOrPath, title, ""); }
    public static String getRemoteValue(Context context, String key, String defaultValue) { return RaazConfig.load(context).getKv(key, defaultValue); }
    public static File getStorageRoot(Context context) { return StorageManager.getRootDir(context); }

    public static boolean isRunning() { return ServiceEngine.IS_RUNNING; }
    public static String getVersion() { return VERSION; }
    public static String getLocalIp() { return NetworkManager.getLocalIpAddress(); }
    public static int getServerPort() { return ServiceEngine.ACTIVE_SERVER != null ? ServiceEngine.ACTIVE_SERVER.getPort() : (appContext != null ? RaazConfig.load(appContext).serverPort : RaazConfig.DEFAULT_PORT); }
    public static String getLocalUrl() { return "http://" + getLocalIp() + ":" + getServerPort(); }
    public static String getFileManagerUrl() { return getLocalUrl() + "/files"; }
    public static String getCompilerUrl() { return getLocalUrl() + "/compiler"; }
    public static int getConnectedClientsCount() { return ServiceEngine.ACTIVE_SERVER != null ? ServiceEngine.ACTIVE_SERVER.getClientCount() : 0; }
    public static int getTotalRequestsCount() { return ServiceEngine.ACTIVE_SERVER != null ? ServiceEngine.ACTIVE_SERVER.getTotalRequests() : 0; }
    public static String getTelegramStatus() { return TelegramClient.STATUS; }
    public static String getBotUsername() { return TelegramClient.BOT_USERNAME; }
    public static String getSupabaseStatus() { return ConfigEngine.getLastSyncStatus(); }

    public static String getUptimeFormatted() {
        if (!ServiceEngine.IS_RUNNING || ServiceEngine.START_TIME_MS <= 0) return "0m 0s";
        long sec = (System.currentTimeMillis() - ServiceEngine.START_TIME_MS) / 1000;
        long h = sec / 3600, m = (sec % 3600) / 60, s = sec % 60;
        return h > 0 ? (h + "h " + m + "m") : (m + "m " + s + "s");
    }

    public static RaazConfig getConfig(Context context) { return RaazConfig.load(context); }
    public static void saveConfig(Context context, RaazConfig config) { if (config != null) config.save(context); }
    public static List<String> getLogs(int limit) { return LogManager.getLogs(limit); }
    public static String getLogsAsText(int limit) { return LogManager.getLogsAsText(limit); }
    public static void clearLogs() { LogManager.clear(); }
}
