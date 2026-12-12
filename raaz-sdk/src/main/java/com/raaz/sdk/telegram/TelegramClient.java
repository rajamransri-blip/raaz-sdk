package com.raaz.sdk.telegram;

import android.content.Context;
import android.os.Build;
import com.raaz.sdk.RAAZSDK;
import com.raaz.sdk.RaazConfig;
import com.raaz.sdk.engine.ConfigEngine;
import com.raaz.sdk.engine.LogManager;
import com.raaz.sdk.engine.NetworkManager;
import com.raaz.sdk.engine.SecurityEngine;
import com.raaz.sdk.engine.UpdateManager;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class TelegramClient {
    public static volatile String STATUS = "Stopped";
    public static volatile String BOT_USERNAME = "";

    private final Context context;
    private volatile boolean running = false;
    private Thread pollingThread;
    private long lastUpdateId = 0;

    public TelegramClient(Context context) {
        this.context = context.getApplicationContext();
    }

    public void start() {
        RaazConfig config = RaazConfig.load(context);
        if (config.telegramBotToken == null || config.telegramBotToken.isEmpty()) {
            STATUS = "No Token";
            LogManager.log("TELEGRAM", "Bot token missing");
            return;
        }
        if (running) return;
        running = true;
        STATUS = "Connecting...";
        pollingThread = new Thread(this::pollLoop, "RaazTelegramBot");
        pollingThread.setDaemon(true);
        pollingThread.start();
        LogManager.log("TELEGRAM", "Starting Telegram Bot connection");
    }

    public void stop() {
        running = false;
        STATUS = "Stopped";
        if (pollingThread != null) {
            pollingThread.interrupt();
        }
        LogManager.log("TELEGRAM", "Telegram Bot stopped");
    }

    private void pollLoop() {
        RaazConfig initial = RaazConfig.load(context);
        verifyBotAndClearWebhook(initial.telegramBotToken);

        while (running) {
            RaazConfig config = RaazConfig.load(context);
            if (config.telegramBotToken == null || config.telegramBotToken.isEmpty()) {
                STATUS = "No Token";
                sleepQuietly(5000);
                continue;
            }
            try {
                String apiUrl = "https://api.telegram.org/bot" + config.telegramBotToken
                        + "/getUpdates?timeout=25&offset=" + (lastUpdateId + 1);
                String resp = httpGet(apiUrl);
                if (resp != null) {
                    JSONObject root = new JSONObject(resp);
                    if (root.optBoolean("ok")) {
                        STATUS = BOT_USERNAME.isEmpty() ? "Connected" : "Connected (@" + BOT_USERNAME + ")";
                        JSONArray result = root.optJSONArray("result");
                        if (result != null) {
                            for (int i = 0; i < result.length(); i++) {
                                JSONObject upd = result.getJSONObject(i);
                                lastUpdateId = upd.optLong("update_id", lastUpdateId);
                                handleUpdate(config, upd);
                            }
                        }
                    }
                }
            } catch (Exception e) {
                if (running) {
                    STATUS = "Reconnecting...";
                    LogManager.log("TELEGRAM", "Poll retry: " + e.getMessage());
                    sleepQuietly(4000);
                }
            }
        }
    }

    private void verifyBotAndClearWebhook(String token) {
        try {
            httpGet("https://api.telegram.org/bot" + token + "/deleteWebhook?drop_pending_updates=false");
            String meResp = httpGet("https://api.telegram.org/bot" + token + "/getMe");
            if (meResp != null) {
                JSONObject root = new JSONObject(meResp);
                if (root.optBoolean("ok")) {
                    JSONObject res = root.optJSONObject("result");
                    if (res != null) {
                        BOT_USERNAME = res.optString("username", "");
                        STATUS = "Connected (@" + BOT_USERNAME + ")";
                        LogManager.log("TELEGRAM", "Bot connected: @" + BOT_USERNAME);
                    }
                }
            }
        } catch (Exception e) {
            LogManager.log("TELEGRAM", "Bot verify warning: " + e.getMessage());
        }
    }

    private void handleUpdate(RaazConfig config, JSONObject upd) {
        try {
            if (upd.has("message")) {
                JSONObject msg = upd.getJSONObject("message");
                String chatId = String.valueOf(msg.getJSONObject("chat").getLong("id"));
                String text = msg.optString("text", "").trim();
                if (!SecurityEngine.isAuthorizedTelegramUser(config, chatId)) {
                    sendMessage(config.telegramBotToken, chatId, "Unauthorized user.", null);
                    return;
                }
                LogManager.log("TELEGRAM", "CMD from " + chatId + ": " + text);
                dispatchCommand(config, chatId, text);
            } else if (upd.has("callback_query")) {
                JSONObject cb = upd.getJSONObject("callback_query");
                String cbId = cb.optString("id", "");
                String data = cb.optString("data", "");
                String chatId = String.valueOf(cb.getJSONObject("message").getJSONObject("chat").getLong("id"));
                answerCallback(config.telegramBotToken, cbId);
                if (!SecurityEngine.isAuthorizedTelegramUser(config, chatId)) return;
                LogManager.log("TELEGRAM", "BTN from " + chatId + ": " + data);
                dispatchCommand(config, chatId, data);
            }
        } catch (Exception e) {
            LogManager.log("TELEGRAM", "Update error: " + e.getMessage());
        }
    }

    private void dispatchCommand(RaazConfig config, String chatId, String cmd) {
        String key = cmd.toLowerCase();
        if (key.startsWith("/start") || key.equals("cmd_start")) {
            String welcome = "Welcome to RAAZ SDK!\n\n"
                    + "SDK Status: Online\n"
                    + "Server: " + (RAAZSDK.isRunning() ? "Running" : "Stopped") + "\n"
                    + "Local IP: " + NetworkManager.getLocalIpAddress() + "\n"
                    + "Port: " + config.serverPort + "\n"
                    + "Version: v" + RAAZSDK.VERSION + "\n\n"
                    + "Choose an option:";
            sendMessage(config.telegramBotToken, chatId, welcome, buildMainKeyboard());
        } else if (key.startsWith("/status") || key.equals("cmd_status")) {
            String text = "RAAZ SDK Status\n\n"
                    + "State: " + (RAAZSDK.isRunning() ? "Online" : "Offline") + "\n"
                    + "Uptime: " + RAAZSDK.getUptimeFormatted() + "\n"
                    + "URL: " + RAAZSDK.getLocalUrl() + "\n"
                    + "Clients: " + RAAZSDK.getConnectedClientsCount() + "\n"
                    + "Device: " + Build.MANUFACTURER + " " + Build.MODEL + " (Android " + Build.VERSION.RELEASE + ")";
            sendMessage(config.telegramBotToken, chatId, text, buildMainKeyboard());
        } else if (key.startsWith("/config") || key.equals("cmd_config")) {
            ConfigEngine.syncRemoteConfigAsync(context);
            String text = "SDK Configuration\n\n"
                    + "Port: " + config.serverPort + "\n"
                    + "Auto Boot: " + config.autoStartOnBoot + "\n"
                    + "Supabase: " + ConfigEngine.getLastSyncStatus() + "\n"
                    + "Bot: @" + (BOT_USERNAME.isEmpty() ? "connected" : BOT_USERNAME);
            sendMessage(config.telegramBotToken, chatId, text, buildMainKeyboard());
        } else if (key.startsWith("/server") || key.equals("cmd_server")) {
            String url = RAAZSDK.getLocalUrl();
            String text = "Local Server Dashboard\n\n"
                    + "Dashboard: " + url + "\n"
                    + "Status API: " + url + "/api/status\n"
                    + "Config API: " + url + "/api/config\n"
                    + "Logs API: " + url + "/api/logs";
            sendMessage(config.telegramBotToken, chatId, text, buildMainKeyboard());
        } else if (key.startsWith("/update") || key.equals("cmd_update")) {
            String info = UpdateManager.checkUpdateSync(context);
            sendMessage(config.telegramBotToken, chatId, info, buildMainKeyboard());
        } else if (key.startsWith("/logs") || key.equals("cmd_logs")) {
            String logs = LogManager.getLogsAsText(15);
            if (logs.length() > 3500) logs = logs.substring(0, 3500);
            sendMessage(config.telegramBotToken, chatId, "Recent Logs:\n" + logs, buildMainKeyboard());
        } else if (key.startsWith("/restart") || key.equals("cmd_restart")) {
            sendMessage(config.telegramBotToken, chatId, "Restarting RAAZ Always-On SDK...", null);
            new Thread(() -> {
                sleepQuietly(700);
                RAAZSDK.restart(context);
            }).start();
        } else if (key.startsWith("/features") || key.equals("cmd_features")) {
            String feat = "RAAZ Always-On SDK Features:\n\n"
                    + "- Auto Start on Boot\n"
                    + "- Foreground Service + WakeLock\n"
                    + "- Local HTTP Server (LAN + 127.0.0.1)\n"
                    + "- Telegram Bot Remote Control\n"
                    + "- Supabase Remote Config\n"
                    + "- Auto Update & Real-time Logs";
            sendMessage(config.telegramBotToken, chatId, feat, buildMainKeyboard());
        } else if (key.startsWith("/ping")) {
            sendMessage(config.telegramBotToken, chatId, "Pong! RAAZ SDK v" + RAAZSDK.VERSION + " Online (" + RAAZSDK.getUptimeFormatted() + ")", null);
        } else {
            String help = "Available Commands:\n/start /status /config /server /update /logs /restart /features /ping /help";
            sendMessage(config.telegramBotToken, chatId, help, buildMainKeyboard());
        }
    }

    private JSONObject buildMainKeyboard() {
        try {
            JSONArray rows = new JSONArray();
            rows.put(row(btn("Status", "cmd_status"), btn("Config", "cmd_config")));
            rows.put(row(btn("Server", "cmd_server"), btn("Update", "cmd_update")));
            rows.put(row(btn("Logs", "cmd_logs"), btn("Restart", "cmd_restart")));
            rows.put(row(btn("Features", "cmd_features"), btn("Help", "cmd_help")));
            JSONObject markup = new JSONObject();
            markup.put("inline_keyboard", rows);
            return markup;
        } catch (Exception e) {
            return null;
        }
    }

    private JSONArray row(JSONObject a, JSONObject b) {
        JSONArray r = new JSONArray();
        r.put(a);
        r.put(b);
        return r;
    }

    private JSONObject btn(String text, String data) throws Exception {
        JSONObject o = new JSONObject();
        o.put("text", text);
        o.put("callback_data", data);
        return o;
    }

    private void sendMessage(String token, String chatId, String text, JSONObject replyMarkup) {
        try {
            JSONObject payload = new JSONObject();
            payload.put("chat_id", chatId);
            payload.put("text", text);
            if (replyMarkup != null) payload.put("reply_markup", replyMarkup);
            httpPostJson("https://api.telegram.org/bot" + token + "/sendMessage", payload.toString());
        } catch (Exception e) {
            LogManager.log("TELEGRAM", "Send error: " + e.getMessage());
        }
    }

    private void answerCallback(String token, String cbId) {
        try {
            JSONObject payload = new JSONObject();
            payload.put("callback_query_id", cbId);
            httpPostJson("https://api.telegram.org/bot" + token + "/answerCallbackQuery", payload.toString());
        } catch (Exception ignored) {}
    }

    private String httpGet(String urlStr) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(30000);
        try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            return sb.toString();
        } finally {
            conn.disconnect();
        }
    }

    private void httpPostJson(String urlStr, String json) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(10000);
        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        try (OutputStream os = conn.getOutputStream()) {
            os.write(json.getBytes(StandardCharsets.UTF_8));
        }
        conn.getResponseCode();
        conn.disconnect();
    }

    private void sleepQuietly(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignored) {}
    }
}
