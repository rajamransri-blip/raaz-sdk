package com.raaz.sdk.engine;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import com.raaz.sdk.ui.RaazMediaActivity;
import java.io.File;

public class MediaManager {
    private static final String MEDIA_CHANNEL = "raaz_sdk_media_alerts";
    public static volatile String LAST_MEDIA_TYPE = "";
    public static volatile String LAST_MEDIA_SOURCE = "";
    public static volatile String LAST_MEDIA_TITLE = "";
    public static volatile String LAST_MEDIA_LAN_PATH = "";

    public static void openMedia(Context context, String type, String source, String title, String lanRelPath) {
        LAST_MEDIA_TYPE = type;
        LAST_MEDIA_SOURCE = source;
        LAST_MEDIA_TITLE = title != null ? title : "RAAZ Media";
        LAST_MEDIA_LAN_PATH = lanRelPath != null ? lanRelPath : "";

        LogManager.log("MEDIA", "Opening " + type + ": " + LAST_MEDIA_TITLE);

        Intent intent = new Intent(context.getApplicationContext(), RaazMediaActivity.class);
        intent.putExtra(RaazMediaActivity.EXTRA_TYPE, type);
        intent.putExtra(RaazMediaActivity.EXTRA_SOURCE, source);
        intent.putExtra(RaazMediaActivity.EXTRA_TITLE, LAST_MEDIA_TITLE);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        try {
            context.getApplicationContext().startActivity(intent);
        } catch (Exception e) {
            LogManager.log("MEDIA", "Direct launch fallback to notification: " + e.getMessage());
        }

        postMediaNotification(context, type, LAST_MEDIA_TITLE, intent);
    }

    public static void openLocalMediaFile(Context context, File file) {
        String type = StorageManager.isVideoFile(file.getName()) ? "video" : "image";
        String rel = StorageManager.getRelativePath(context, file);
        openMedia(context, type, file.getAbsolutePath(), file.getName(), rel);
    }

    private static void postMediaNotification(Context context, String type, String title, Intent intent) {
        try {
            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationChannel ch = new NotificationChannel(
                        MEDIA_CHANNEL, "RAAZ Media & Updates", NotificationManager.IMPORTANCE_HIGH);
                nm.createNotificationChannel(ch);
            }
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
            PendingIntent pi = PendingIntent.getActivity(context, 8091, intent, flags);

            Notification.Builder b = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    ? new Notification.Builder(context, MEDIA_CHANNEL)
                    : new Notification.Builder(context);
            Notification n = b.setContentTitle("RAAZ " + type.toUpperCase() + " Ready")
                    .setContentText("Tap to play: " + title)
                    .setSmallIcon(android.R.drawable.ic_media_play)
                    .setAutoCancel(true)
                    .setContentIntent(pi)
                    .build();
            nm.notify(8091, n);
        } catch (Exception ignored) {}
    }
}
