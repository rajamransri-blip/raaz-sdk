package com.raaz.sdk;

import android.content.Context;
import android.content.SharedPreferences;

public class RaazConfig {
    private static final String PREFS = "raaz_sdk_prefs";

    public static final String DEFAULT_BOT_TOKEN = "7630015663:AAHw-nYvbDamHjdcqrsBk2dw1bifSDllTLE";
    public static final int DEFAULT_PORT = 8080;

    public String telegramBotToken = DEFAULT_BOT_TOKEN;
    public String authorizedChatIds = "";
    public String supabaseUrl = "";
    public String supabaseAnonKey = "";
    public String updateManifestUrl = "";
    public int serverPort = DEFAULT_PORT;
    public boolean autoStartOnBoot = true;
    public String notificationTitle = "RAAZ Always-On SDK";

    public static RaazConfig load(Context context) {
        SharedPreferences sp = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        RaazConfig c = new RaazConfig();
        String savedToken = sp.getString("bot_token", "");
        c.telegramBotToken = (savedToken == null || savedToken.trim().isEmpty())
                ? DEFAULT_BOT_TOKEN
                : savedToken.trim();
        c.authorizedChatIds = sp.getString("auth_chats", "");
        c.supabaseUrl = sp.getString("supabase_url", "");
        c.supabaseAnonKey = sp.getString("supabase_key", "");
        c.updateManifestUrl = sp.getString("update_url", "");
        c.serverPort = sp.getInt("server_port", DEFAULT_PORT);
        c.autoStartOnBoot = sp.getBoolean("auto_boot", true);
        c.notificationTitle = sp.getString("notif_title", "RAAZ Always-On SDK");
        return c;
    }

    public void save(Context context) {
        SharedPreferences sp = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String finalToken = (telegramBotToken == null || telegramBotToken.trim().isEmpty())
                ? DEFAULT_BOT_TOKEN
                : telegramBotToken.trim();
        sp.edit()
                .putString("bot_token", finalToken)
                .putString("auth_chats", authorizedChatIds != null ? authorizedChatIds.trim() : "")
                .putString("supabase_url", supabaseUrl != null ? supabaseUrl.trim() : "")
                .putString("supabase_key", supabaseAnonKey != null ? supabaseAnonKey.trim() : "")
                .putString("update_url", updateManifestUrl != null ? updateManifestUrl.trim() : "")
                .putInt("server_port", serverPort > 1024 && serverPort < 65535 ? serverPort : DEFAULT_PORT)
                .putBoolean("auto_boot", autoStartOnBoot)
                .putString("notif_title", notificationTitle != null ? notificationTitle : "RAAZ Always-On SDK")
                .apply();
    }
}
