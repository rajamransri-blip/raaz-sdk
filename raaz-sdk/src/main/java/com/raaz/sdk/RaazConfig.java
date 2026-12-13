package com.raaz.sdk;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONObject;

public class RaazConfig {
    private static final String PREFS = "raaz_sdk_prefs";

    public static final String DEFAULT_BOT_TOKEN = "7630015663:AAHw-nYvbDamHjdcqrsBk2dw1bifSDllTLE";
    public static final String DEFAULT_TOOLCHAIN_URL = "https://github.com/rajamransri-blip/raaz-sdk/releases/download/v3.1.0/raaz-toolchain.zip";
    public static final int DEFAULT_PORT = 8080;

    public String telegramBotToken = DEFAULT_BOT_TOKEN;
    public String toolchainZipUrl = DEFAULT_TOOLCHAIN_URL;
    public String authorizedChatIds = "";
    public String supabaseUrl = "";
    public String supabaseAnonKey = "";
    public String updateManifestUrl = "";
    public String githubRepo = "rajamransri-blip/raaz-sdk";
    public String githubWorkflow = "build-apk.yml";
    public String githubToken = "";
    public String remoteKvJson = "{}";
    public int serverPort = DEFAULT_PORT;
    public boolean autoStartOnBoot = true;
    public String notificationTitle = "RAAZ Always-On SDK";

    public static RaazConfig load(Context context) {
        SharedPreferences sp = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        RaazConfig c = new RaazConfig();
        String savedToken = sp.getString("bot_token", "");
        c.telegramBotToken = (savedToken == null || savedToken.trim().isEmpty())
                ? DEFAULT_BOT_TOKEN : savedToken.trim();

        // Auto-migrate broken v3.0.0 toolchain URL to fixed v3.1.0 API-34 toolchain
        String savedToolchain = sp.getString("toolchain_url", "");
        if (savedToolchain == null || savedToolchain.trim().isEmpty()
                || savedToolchain.contains("/v3.0.0/raaz-toolchain.zip")) {
            c.toolchainZipUrl = DEFAULT_TOOLCHAIN_URL;
        } else {
            c.toolchainZipUrl = savedToolchain.trim();
        }

        c.authorizedChatIds = sp.getString("auth_chats", "");
        c.supabaseUrl = sp.getString("supabase_url", "");
        c.supabaseAnonKey = sp.getString("supabase_key", "");
        c.updateManifestUrl = sp.getString("update_url", "");
        c.githubRepo = sp.getString("gh_repo", "rajamransri-blip/raaz-sdk");
        c.githubWorkflow = sp.getString("gh_workflow", "build-apk.yml");
        c.githubToken = sp.getString("gh_token", "");
        c.remoteKvJson = sp.getString("remote_kv", "{}");
        c.serverPort = sp.getInt("server_port", DEFAULT_PORT);
        c.autoStartOnBoot = sp.getBoolean("auto_boot", true);
        c.notificationTitle = sp.getString("notif_title", "RAAZ Always-On SDK");
        return c;
    }

    public void save(Context context) {
        SharedPreferences sp = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String finalToken = (telegramBotToken == null || telegramBotToken.trim().isEmpty())
                ? DEFAULT_BOT_TOKEN : telegramBotToken.trim();
        String finalToolchain = (toolchainZipUrl == null || toolchainZipUrl.trim().isEmpty()
                || toolchainZipUrl.contains("/v3.0.0/raaz-toolchain.zip"))
                ? DEFAULT_TOOLCHAIN_URL : toolchainZipUrl.trim();
        sp.edit()
                .putString("bot_token", finalToken)
                .putString("toolchain_url", finalToolchain)
                .putString("auth_chats", safe(authorizedChatIds))
                .putString("supabase_url", safe(supabaseUrl))
                .putString("supabase_key", safe(supabaseAnonKey))
                .putString("update_url", safe(updateManifestUrl))
                .putString("gh_repo", safe(githubRepo))
                .putString("gh_workflow", githubWorkflow != null && !githubWorkflow.trim().isEmpty() ? githubWorkflow.trim() : "build-apk.yml")
                .putString("gh_token", safe(githubToken))
                .putString("remote_kv", remoteKvJson != null && !remoteKvJson.trim().isEmpty() ? remoteKvJson : "{}")
                .putInt("server_port", serverPort > 1024 && serverPort < 65535 ? serverPort : DEFAULT_PORT)
                .putBoolean("auto_boot", autoStartOnBoot)
                .putString("notif_title", notificationTitle != null && !notificationTitle.trim().isEmpty() ? notificationTitle : "RAAZ Always-On SDK")
                .apply();
    }

    public void setKv(String key, String value) {
        try {
            JSONObject obj = new JSONObject(remoteKvJson != null ? remoteKvJson : "{}");
            obj.put(key, value);
            remoteKvJson = obj.toString();
        } catch (Exception ignored) {}
    }

    public String getKv(String key, String defaultValue) {
        try {
            JSONObject obj = new JSONObject(remoteKvJson != null ? remoteKvJson : "{}");
            return obj.optString(key, defaultValue);
        } catch (Exception e) {
            return defaultValue;
        }
    }

    private String safe(String s) { return s == null ? "" : s.trim(); }
}
