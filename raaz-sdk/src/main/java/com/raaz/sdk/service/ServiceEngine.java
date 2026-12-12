package com.raaz.sdk.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;
import com.raaz.sdk.RaazConfig;
import com.raaz.sdk.engine.ConfigEngine;
import com.raaz.sdk.engine.LogManager;
import com.raaz.sdk.engine.NetworkManager;
import com.raaz.sdk.server.LocalServer;
import com.raaz.sdk.telegram.TelegramClient;

public class ServiceEngine extends Service {
    private static final String CHANNEL_ID = "raaz_sdk_always_on_channel";
    private static final int NOTIF_ID = 8080;

    public static volatile boolean IS_RUNNING = false;
    public static volatile long START_TIME_MS = 0L;
    public static volatile LocalServer ACTIVE_SERVER = null;

    private TelegramClient telegramClient;
    private PowerManager.WakeLock wakeLock;

    @Override
    public void onCreate() {
        super.onCreate();
        createChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        RaazConfig config = RaazConfig.load(this);
        String ip = NetworkManager.getLocalIpAddress();
        Notification notif = buildNotification(config.notificationTitle,
                "Server Running • http://" + ip + ":" + config.serverPort);

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        } else {
            startForeground(NOTIF_ID, notif);
        }

        acquireWakeLock();

        if (ACTIVE_SERVER != null) {
            ACTIVE_SERVER.stop();
        }
        ACTIVE_SERVER = new LocalServer(this, config.serverPort);
        ACTIVE_SERVER.start();

        if (telegramClient != null) {
            telegramClient.stop();
        }
        telegramClient = new TelegramClient(this);
        telegramClient.start();

        ConfigEngine.syncRemoteConfigAsync(this);

        IS_RUNNING = true;
        START_TIME_MS = System.currentTimeMillis();
        LogManager.log("SERVICE", "RAAZ Always-On Service running");
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        IS_RUNNING = false;
        if (ACTIVE_SERVER != null) {
            ACTIVE_SERVER.stop();
            ACTIVE_SERVER = null;
        }
        if (telegramClient != null) {
            telegramClient.stop();
            telegramClient = null;
        }
        releaseWakeLock();
        LogManager.log("SERVICE", "RAAZ Always-On Service stopped");
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void acquireWakeLock() {
        try {
            if (wakeLock == null) {
                PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
                if (pm != null) {
                    wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "RAAZSDK::AlwaysOnWakeLock");
                }
            }
            if (wakeLock != null && !wakeLock.isHeld()) {
                wakeLock.acquire();
            }
        } catch (Exception e) {
            LogManager.log("SERVICE", "WakeLock skipped: " + e.getMessage());
        }
    }

    private void releaseWakeLock() {
        try {
            if (wakeLock != null && wakeLock.isHeld()) {
                wakeLock.release();
            }
        } catch (Exception ignored) {}
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID, "RAAZ Always-On SDK", NotificationManager.IMPORTANCE_LOW);
            ch.setDescription("Keeps Local Server & Telegram Bot Control active");
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(ch);
        }
    }

    private Notification buildNotification(String title, String text) {
        Notification.Builder b = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);
        return b.setContentTitle(title)
                .setContentText(text)
                .setSmallIcon(android.R.drawable.stat_notify_sync)
                .setOngoing(true)
                .build();
    }
}
