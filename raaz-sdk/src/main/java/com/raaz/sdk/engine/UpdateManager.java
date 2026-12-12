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
            return "Current SDK: v" + RAAZSDK.VERSION + "\nSend an .apk directly here OR use:\n/update https://your-link/app.apk";
        }
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(config.updateManifestUrl).openConnection();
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
                String dl = json.optString("download_url", "");
                if (!latest.equals(RAAZSDK.VERSION) && !dl.isEmpty()) {
                    return downloadAndInstallApk(context, dl, "update_v" + latest + ".apk");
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
            File outFile = new File(StorageManager.getUpdatesDir(context), StorageManager.sanitizeFileName(fileName));
            conn = (HttpURLConnection) new URL(apkUrl).openConnection();
            conn.setInstanceFollowRedirects(true);
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(60000);
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) return "APK download failed (HTTP " + code + ")";
            InputStream in = conn.getInputStream();
            FileOutputStream fos = new FileOutputStream(outFile);
            byte[] buf = new byte[16384];
            int len;
            while ((len = in.read(buf)) != -1) fos.write(buf, 0, len);
            fos.flush();
            fos.close();
            in.close();
            return installApk(context, outFile);
        } catch (Exception e) {
            return "APK Download Error: " + e.getMessage();
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    public static File getLatestLocalApk(Context context) {
        File[] files = StorageManager.getUpdatesDir(context).listFiles();
        if (files == null) return null;
        File latest = null;
        for (File f : files) {
            if (f.isFile() && f.getName().toLowerCase().endsWith(".apk")) {
                if (latest == null || f.lastModified() > latest.lastModified()) latest = f;
            }
        }
        return latest;
    }

    public static String installApk(Context context, File apkFile) {
        if (apkFile == null || !apkFile.exists()) return "No APK found in updates folder.";
        Context appCtx = context.getApplicationContext();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !appCtx.getPackageManager().canRequestPackageInstalls()) {
            Intent perm = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + appCtx.getPackageName()));
            perm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try { appCtx.startActivity(perm); } catch (Exception ignored) {}
            postInstallNotification(appCtx, "Allow Install Unknown Apps", "Tap to allow installing " + apkFile.getName(), perm);
            return "APK saved (" + StorageManager.formatSize(apkFile.length()) + "). Allow 'Install unknown apps' on phone, then tap Install Latest APK.";
        }
        Uri uri = RaazFileProvider.getUriForFile(appCtx, apkFile);
        Intent install = new Intent(Intent.ACTION_VIEW);
        install.setDataAndType(uri, "application/vnd.android.package-archive");
        install.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try { appCtx.startActivity(install); } catch (Exception ignored) {}
        postInstallNotification(appCtx, "RAAZ APK Ready to Install", "Tap to install " + apkFile.getName(), install);
        return "Installer Ready!\nFile: " + apkFile.getName() + "\nSize: " + StorageManager.formatSize(apkFile.length());
    }

    private static void postInstallNotification(Context context, String title, String text, Intent intent) {
        try {
            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                nm.createNotificationChannel(new NotificationChannel(
                        UPDATE_CHANNEL, "RAAZ Media & Updates", NotificationManager.IMPORTANCE_HIGH));
            }
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
            PendingIntent pi = PendingIntent.getActivity(context, 8092, intent, flags);
            Notification.Builder b = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    ? new Notification.Builder(context, UPDATE_CHANNEL) : new Notification.Builder(context);
            nm.notify(8092, b.setContentTitle(title).setContentText(text)
                    .setSmallIcon(android.R.drawable.stat_sys_download_done)
                    .setAutoCancel(true).setContentIntent(pi).build());
        } catch (Exception ignored) {}
    }
}
