package com.raaz.sdk.engine;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import com.raaz.sdk.RAAZSDK;
import com.raaz.sdk.RaazConfig;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class UpdateManager {
    private static final String UPDATE_CHANNEL = "raaz_sdk_media_alerts";

    public static String checkUpdateSync(Context context) {
        RaazConfig config = RaazConfig.load(context);
        if (config.updateManifestUrl == null || config.updateManifestUrl.isEmpty()) {
            return "Current Version: v" + RAAZSDK.VERSION
                    + "\nSend an .apk file directly here OR use:\n/update https://your-link/app.apk";
        }
        HttpURLConnection conn = null;
        try {
            URL url = new URL(config.updateManifestUrl);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);
            int code = conn.getResponseCode();
            if (code >= 200 && code < 300) {
                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
                br.close();
                JSONObject json = new JSONObject(sb.toString());
                String latest = json.optString("version", RAAZSDK.VERSION);
                String downloadUrl = json.optString("download_url", "");
                if (!latest.equals(RAAZSDK.VERSION) && !downloadUrl.isEmpty()) {
                    return downloadAndInstallApk(context, downloadUrl, "update_v" + latest + ".apk");
                }
                return "Up to date! Running v" + RAAZSDK.VERSION;
            }
            return "Update check failed (HTTP " + code + ")";
        } catch (Exception e) {
            return "Update check error: " + e.getMessage();
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    public static String downloadAndInstallApk(Context context, String apkUrl, String fileName) {
        HttpURLConnection conn = null;
        try {
            File outDir = StorageManager.getUpdatesDir(context);
            File outFile = new File(outDir, StorageManager.sanitizeFileName(fileName));
            conn = (HttpURLConnection) new URL(apkUrl).openConnection();
            conn.setInstanceFollowRedirects(true);
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(60000);
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) {
                return "APK download failed (HTTP " + code + ")";
            }
            InputStream in = conn.getInputStream();
            FileOutputStream fos = new FileOutputStream(outFile);
            byte[] buf = new byte[16384];
            int len;
            while ((len = in.read(buf)) != -1) {
                fos.write(buf, 0, len);
            }
            fos.flush();
            fos.close();
            in.close();

            LogManager.log("UPDATE", "Downloaded APK: " + outFile.getName() + " (" + StorageManager.formatSize(outFile.length()) + ")");
            return installApk(context, outFile);
        } catch (Exception e) {
            LogManager.log("UPDATE", "Download error: " + e.getMessage());
            return "APK Download Error: " + e.getMessage();
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    public static File getLatestLocalApk(Context context) {
        File dir = StorageManager.getUpdatesDir(context);
        File[] files = dir.listFiles();
        if (files == null || files.length == 0) return null;
        File latest = null;
        for (File f : files) {
            if (f.isFile() && f.getName().toLowerCase().endsWith(".apk")) {
                if (latest == null || f.lastModified() > latest.lastModified()) {
                    latest = f;
                }
            }
        }
        return latest;
    }

    public static String installApk(Context context, File apkFile) {
        if (apkFile == null || !apkFile.exists()) {
            return "No APK file found in updates folder.";
        }
        Context appCtx = context.getApplicationContext();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (!appCtx.getPackageManager().canRequestPackageInstalls()) {
                Intent permIntent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + appCtx.getPackageName()));
                permIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try {
                    appCtx.startActivity(permIntent);
                } catch (Exception ignored) {}
                postInstallNotification(appCtx, "Allow Unknown Apps Permission",
                        "Tap to allow app installs for " + apkFile.getName(), permIntent);
                return "APK saved (" + StorageManager.formatSize(apkFile.length()) + ").\nEnable 'Install unknown apps' on phone, then tap 'Install Latest APK'.";
            }
        }

        Uri apkUri = RaazFileProvider.getUriForFile(appCtx, apkFile);
        Intent installIntent = new Intent(Intent.ACTION_VIEW);
        installIntent.setDataAndType(apkUri, "application/vnd.android.package-archive");
        installIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);

        try {
            appCtx.startActivity(installIntent);
        } catch (Exception e) {
            LogManager.log("UPDATE", "Install prompt via notification: " + e.getMessage());
        }

        postInstallNotification(appCtx, "RAAZ In-App Update Ready",
                "Tap to install " + apkFile.getName(), installIntent);

        return "Update Installer Launched!\nFile: " + apkFile.getName()
                + "\nSize: " + StorageManager.formatSize(apkFile.length())
                + "\n(Tap notification on phone if screen was locked)";
    }

    private static void postInstallNotification(Context context, String title, String text, Intent intent) {
        try {
            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationChannel ch = new NotificationChannel(
                        UPDATE_CHANNEL, "RAAZ Media & Updates", NotificationManager.IMPORTANCE_HIGH);
                nm.createNotificationChannel(ch);
            }
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
            PendingIntent pi = PendingIntent.getActivity(context, 8092, intent, flags);

            Notification.Builder b = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    ? new Notification.Builder(context, UPDATE_CHANNEL)
                    : new Notification.Builder(context);
            Notification n = b.setContentTitle(title)
                    .setContentText(text)
                    .setSmallIcon(android.R.drawable.stat_sys_download_done)
                    .setAutoCancel(true)
                    .setContentIntent(pi)
                    .build();
            nm.notify(8092, n);
        } catch (Exception ignored) {}
    }
}
