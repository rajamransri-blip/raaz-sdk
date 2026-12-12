package com.raaz.sdk.engine;

import android.content.Context;
import com.raaz.sdk.RaazConfig;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class ConfigEngine {
    private static volatile String lastRemoteSyncStatus = "Local Config Active";

    public static String getLastSyncStatus() {
        return lastRemoteSyncStatus;
    }

    public static void syncRemoteConfigAsync(final Context context) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                RaazConfig config = RaazConfig.load(context);
                if (config.supabaseUrl == null || config.supabaseUrl.isEmpty()
                        || config.supabaseAnonKey == null || config.supabaseAnonKey.isEmpty()) {
                    lastRemoteSyncStatus = "Local Only (Supabase not set)";
                    return;
                }
                HttpURLConnection conn = null;
                try {
                    String base = config.supabaseUrl.endsWith("/")
                            ? config.supabaseUrl.substring(0, config.supabaseUrl.length() - 1)
                            : config.supabaseUrl;
                    URL url = new URL(base + "/rest/v1/raaz_config?select=*&limit=1");
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("GET");
                    conn.setConnectTimeout(8000);
                    conn.setReadTimeout(8000);
                    conn.setRequestProperty("apikey", config.supabaseAnonKey);
                    conn.setRequestProperty("Authorization", "Bearer " + config.supabaseAnonKey);
                    conn.setRequestProperty("Accept", "application/json");

                    int code = conn.getResponseCode();
                    if (code >= 200 && code < 300) {
                        BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                        StringBuilder sb = new StringBuilder();
                        String line;
                        while ((line = br.readLine()) != null) sb.append(line);
                        br.close();

                        JSONArray arr = new JSONArray(sb.toString());
                        if (arr.length() > 0) {
                            JSONObject row = arr.getJSONObject(0);
                            if (row.has("server_port")) config.serverPort = row.optInt("server_port", config.serverPort);
                            if (row.has("auto_boot")) config.autoStartOnBoot = row.optBoolean("auto_boot", config.autoStartOnBoot);
                            if (row.has("authorized_chat_ids") && !row.isNull("authorized_chat_ids")) {
                                config.authorizedChatIds = row.optString("authorized_chat_ids", config.authorizedChatIds);
                            }
                            config.save(context);
                        }
                        lastRemoteSyncStatus = "Supabase Synced OK";
                        LogManager.log("CONFIG", "Supabase remote config synced");
                    } else {
                        lastRemoteSyncStatus = "Supabase HTTP " + code;
                    }
                } catch (Exception e) {
                    lastRemoteSyncStatus = "Sync Error: " + e.getMessage();
                    LogManager.log("CONFIG", "Supabase sync failed: " + e.getMessage());
                } finally {
                    if (conn != null) conn.disconnect();
                }
            }
        }, "RaazConfigSync").start();
    }

    public static String triggerGitHubCloudBuild(Context context) {
        RaazConfig config = RaazConfig.load(context);
        if (config.githubRepo == null || config.githubRepo.isEmpty()
                || config.githubToken == null || config.githubToken.isEmpty()) {
            return "GitHub Cloud Build not configured.\nSet it via:\n/setgithub owner/repo build-apk.yml ghp_xxx";
        }
        HttpURLConnection conn = null;
        try {
            String api = "https://api.github.com/repos/" + config.githubRepo
                    + "/actions/workflows/" + config.githubWorkflow + "/dispatches";
            conn = (HttpURLConnection) new URL(api).openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);
            conn.setRequestProperty("Authorization", "Bearer " + config.githubToken);
            conn.setRequestProperty("Accept", "application/vnd.github+json");
            conn.setRequestProperty("Content-Type", "application/json");
            byte[] body = "{\"ref\":\"main\"}".getBytes(StandardCharsets.UTF_8);
            OutputStream os = conn.getOutputStream();
            os.write(body);
            os.close();
            int code = conn.getResponseCode();
            if (code == 204 || (code >= 200 && code < 300)) {
                LogManager.log("BUILD", "Triggered GitHub Actions workflow: " + config.githubWorkflow);
                return "Cloud APK Build Triggered!\nRepo: " + config.githubRepo + "\nWorkflow: " + config.githubWorkflow;
            }
            return "GitHub Trigger failed (HTTP " + code + ")";
        } catch (Exception e) {
            return "Cloud build error: " + e.getMessage();
        } finally {
            if (conn != null) conn.disconnect();
        }
    }
}
