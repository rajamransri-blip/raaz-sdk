package com.raaz.sdk.telegram;

import android.content.Context;
import android.os.Build;
import com.raaz.sdk.RAAZSDK;
import com.raaz.sdk.RaazConfig;
import com.raaz.sdk.engine.ConfigEngine;
import com.raaz.sdk.engine.LogManager;
import com.raaz.sdk.engine.MediaManager;
import com.raaz.sdk.engine.NetworkManager;
import com.raaz.sdk.engine.SecurityEngine;
import com.raaz.sdk.engine.StorageManager;
import com.raaz.sdk.engine.UpdateManager;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TelegramClient {
    public static volatile String STATUS = "Stopped";
    public static volatile String BOT_USERNAME = "";

    private final Context context;
    private volatile boolean running = false;
    private Thread pollingThread;
    private ExecutorService workerPool;
    private long lastUpdateId = 0;

    public TelegramClient(Context context) {
        this.context = context.getApplicationContext();
    }

    public void start() {
        RaazConfig config = RaazConfig.load(context);
        if (config.telegramBotToken == null || config.telegramBotToken.isEmpty()) {
            STATUS = "No Token";
            return;
        }
        if (running) return;
        running = true;
        STATUS = "Connecting...";
        workerPool = Executors.newCachedThreadPool();
        pollingThread = new Thread(new Runnable() {
            @Override
            public void run() {
                pollLoop();
            }
        }, "RaazTelegramBot");
        pollingThread.setDaemon(true);
        pollingThread.start();
        LogManager.log("TELEGRAM", "Bot polling started (callbacks enabled)");
    }

    public void stop() {
        running = false;
        STATUS = "Stopped";
        if (pollingThread != null) pollingThread.interrupt();
        if (workerPool != null) workerPool.shutdownNow();
        LogManager.log("TELEGRAM", "Bot stopped");
    }

    private void pollLoop() {
        RaazConfig initial = RaazConfig.load(context);
        verifyBotAndClearWebhook(initial.telegramBotToken);

        while (running) {
            final RaazConfig config = RaazConfig.load(context);
            if (config.telegramBotToken == null || config.telegramBotToken.isEmpty()) {
                STATUS = "No Token";
                sleepQuietly(5000);
                continue;
            }
            try {
                // CRITICAL FIX: explicitly request both message & callback_query updates
                String allowed = URLEncoder.encode("[\"message\",\"callback_query\"]", "UTF-8");
                String apiUrl = "https://api.telegram.org/bot" + config.telegramBotToken
                        + "/getUpdates?timeout=25&offset=" + (lastUpdateId + 1)
                        + "&allowed_updates=" + allowed;
                String resp = httpGet(apiUrl);
                if (resp != null) {
                    JSONObject root = new JSONObject(resp);
                    if (root.optBoolean("ok")) {
                        STATUS = BOT_USERNAME.isEmpty() ? "Connected" : "Connected (@" + BOT_USERNAME + ")";
                        JSONArray result = root.optJSONArray("result");
                        if (result != null) {
                            for (int i = 0; i < result.length(); i++) {
                                final JSONObject upd = result.getJSONObject(i);
                                lastUpdateId = upd.optLong("update_id", lastUpdateId);
                                if (workerPool != null && !workerPool.isShutdown()) {
                                    workerPool.execute(new Runnable() {
                                        @Override
                                        public void run() {
                                            handleUpdate(config, upd);
                                        }
                                    });
                                }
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
                        LogManager.log("TELEGRAM", "Connected as @" + BOT_USERNAME);
                    }
                }
            }
        } catch (Exception e) {
            LogManager.log("TELEGRAM", "Verify warning: " + e.getMessage());
        }
    }

    private void handleUpdate(RaazConfig config, JSONObject upd) {
        try {
            if (upd.has("callback_query")) {
                JSONObject cb = upd.getJSONObject("callback_query");
                String cbId = cb.optString("id", "");
                String data = cb.optString("data", "");
                JSONObject msgObj = cb.optJSONObject("message");
                String chatId = "";
                long messageId = 0;
                if (msgObj != null && msgObj.has("chat")) {
                    chatId = String.valueOf(msgObj.getJSONObject("chat").getLong("id"));
                    messageId = msgObj.optLong("message_id", 0);
                } else if (cb.has("from")) {
                    chatId = String.valueOf(cb.getJSONObject("from").getLong("id"));
                }

                answerCallback(config.telegramBotToken, cbId, "Opening...");
                if (!SecurityEngine.isAuthorizedTelegramUser(config, chatId)) return;
                LogManager.log("TELEGRAM", "Inline Click: " + data);
                handleAction(config, chatId, messageId, data);
                return;
            }

            if (upd.has("message")) {
                JSONObject msg = upd.getJSONObject("message");
                String chatId = String.valueOf(msg.getJSONObject("chat").getLong("id"));
                if (!SecurityEngine.isAuthorizedTelegramUser(config, chatId)) {
                    sendMessage(config.telegramBotToken, chatId, "Unauthorized user.", null);
                    return;
                }

                // Handle Direct Video Upload
                if (msg.has("video")) {
                    JSONObject vid = msg.getJSONObject("video");
                    String fileId = vid.getString("file_id");
                    String fileName = vid.optString("file_name", "tg_video_" + System.currentTimeMillis() + ".mp4");
                    handleTelegramMediaUpload(config, chatId, fileId, fileName, "video");
                    return;
                }

                // Handle Direct Photo Upload
                if (msg.has("photo")) {
                    JSONArray photos = msg.getJSONArray("photo");
                    if (photos.length() > 0) {
                        JSONObject best = photos.getJSONObject(photos.length() - 1);
                        String fileId = best.getString("file_id");
                        String fileName = "tg_photo_" + System.currentTimeMillis() + ".jpg";
                        handleTelegramMediaUpload(config, chatId, fileId, fileName, "image");
                        return;
                    }
                }

                // Handle Direct Document / APK / Video / Image Upload
                if (msg.has("document")) {
                    JSONObject doc = msg.getJSONObject("document");
                    String fileId = doc.getString("file_id");
                    String fileName = doc.optString("file_name", "tg_doc_" + System.currentTimeMillis());
                    handleTelegramDocumentUpload(config, chatId, fileId, fileName);
                    return;
                }

                String text = msg.optString("text", "").trim();
                if (!text.isEmpty()) {
                    LogManager.log("TELEGRAM", "CMD: " + text);
                    handleTextCommand(config, chatId, text);
                }
            }
        } catch (Exception e) {
            LogManager.log("TELEGRAM", "Update handle error: " + e.getMessage());
        }
    }

    private void handleTextCommand(RaazConfig config, String chatId, String text) {
        String[] parts = text.split("\\s+", 3);
        String cmd = parts[0].toLowerCase();

        if (cmd.equals("/start") || cmd.equals("/menu")) {
            handleAction(config, chatId, 0, "menu_main");
        } else if (cmd.equals("/server")) {
            handleAction(config, chatId, 0, "menu_server");
        } else if (cmd.equals("/status")) {
            handleAction(config, chatId, 0, "srv_status");
        } else if (cmd.equals("/logs")) {
            handleAction(config, chatId, 0, "srv_logs");
        } else if (cmd.equals("/config")) {
            handleAction(config, chatId, 0, "menu_config");
        } else if (cmd.equals("/files")) {
            handleAction(config, chatId, 0, "menu_files");
        } else if (cmd.equals("/restart")) {
            handleAction(config, chatId, 0, "srv_restart");
        } else if (cmd.equals("/video")) {
            if (parts.length < 2) {
                sendMessage(config.telegramBotToken, chatId,
                        "Usage:\n/video https://example.com/video.mp4\n\nYa direct Telegram me koi bhi Video send kar do!", buildMediaMenu());
            } else {
                String url = parts[1].trim();
                MediaManager.openMedia(context, "video", url, "Remote Video Stream", "");
                sendMessage(config.telegramBotToken, chatId,
                        "Playing Video URL on device:\n" + url, buildMediaMenu());
            }
        } else if (cmd.equals("/image")) {
            if (parts.length < 2) {
                sendMessage(config.telegramBotToken, chatId,
                        "Usage:\n/image https://example.com/pic.jpg\n\nYa direct Telegram me koi bhi Photo send kar do!", buildMediaMenu());
            } else {
                String url = parts[1].trim();
                MediaManager.openMedia(context, "image", url, "Remote Image", "");
                sendMessage(config.telegramBotToken, chatId,
                        "Displaying Image URL on device:\n" + url, buildMediaMenu());
            }
        } else if (cmd.equals("/update")) {
            if (parts.length < 2) {
                handleAction(config, chatId, 0, "menu_update");
            } else {
                String url = parts[1].trim();
                sendMessage(config.telegramBotToken, chatId, "Downloading APK update...\n" + url, null);
                String res = UpdateManager.downloadAndInstallApk(context, url, "update_" + System.currentTimeMillis() + ".apk");
                sendMessage(config.telegramBotToken, chatId, res, buildUpdateMenu());
            }
        } else if (cmd.equals("/setport") && parts.length >= 2) {
            try {
                int newPort = Integer.parseInt(parts[1].trim());
                if (newPort > 1024 && newPort < 65535) {
                    config.serverPort = newPort;
                    config.save(context);
                    sendMessage(config.telegramBotToken, chatId, "Port updated to " + newPort + ". Restarting server...", null);
                    RAAZSDK.restart(context);
                } else {
                    sendMessage(config.telegramBotToken, chatId, "Port must be between 1025 and 65534.", null);
                }
            } catch (Exception e) {
                sendMessage(config.telegramBotToken, chatId, "Invalid port number.", null);
            }
        } else if (cmd.equals("/setboot") && parts.length >= 2) {
            config.autoStartOnBoot = "on".equalsIgnoreCase(parts[1]) || "true".equalsIgnoreCase(parts[1]);
            config.save(context);
            sendMessage(config.telegramBotToken, chatId, "Auto Start on Boot: " + config.autoStartOnBoot, buildConfigMenu());
        } else if (cmd.equals("/setauth")) {
            config.authorizedChatIds = parts.length >= 2 ? text.substring(8).trim() : "";
            config.save(context);
            sendMessage(config.telegramBotToken, chatId, "Authorized Chat IDs updated.", buildConfigMenu());
        } else if (cmd.equals("/setkv") && parts.length >= 3) {
            config.setKv(parts[1].trim(), parts[2].trim());
            config.save(context);
            sendMessage(config.telegramBotToken, chatId, "Saved Remote Flag:\n" + parts[1] + " = " + parts[2], buildConfigMenu());
        } else if (cmd.equals("/getkv")) {
            sendMessage(config.telegramBotToken, chatId, "Remote KV Flags:\n" + config.remoteKvJson, buildConfigMenu());
        } else if (cmd.equals("/setgithub")) {
            String[] gh = text.split("\\s+");
            if (gh.length >= 4) {
                config.githubRepo = gh[1].trim();
                config.githubWorkflow = gh[2].trim();
                config.githubToken = gh[3].trim();
                config.save(context);
                sendMessage(config.telegramBotToken, chatId, "GitHub Cloud Build configured for " + config.githubRepo, buildUpdateMenu());
            } else {
                sendMessage(config.telegramBotToken, chatId, "Usage:\n/setgithub owner/repo build-apk.yml ghp_token", null);
            }
        } else if (cmd.equals("/build")) {
            String res = ConfigEngine.triggerGitHubCloudBuild(context);
            sendMessage(config.telegramBotToken, chatId, res, buildUpdateMenu());
        } else if (cmd.equals("/ping")) {
            sendMessage(config.telegramBotToken, chatId, "Pong! RAAZ SDK v" + RAAZSDK.VERSION + " | Uptime: " + RAAZSDK.getUptimeFormatted(), null);
        } else {
            handleAction(config, chatId, 0, "menu_help");
        }
    }

    private void handleAction(RaazConfig config, String chatId, long msgId, String action) {
        String url = RAAZSDK.getLocalUrl();
        if ("menu_main".equals(action)) {
            String text = "RAAZ Always-On SDK v" + RAAZSDK.VERSION + "\n\n"
                    + "Status: " + (RAAZSDK.isRunning() ? "Online" : "Offline") + "\n"
                    + "Server: " + url + "\n"
                    + "File Manager: " + url + "/files\n"
                    + "Uptime: " + RAAZSDK.getUptimeFormatted() + "\n\n"
                    + "Select a panel below:";
            sendOrEdit(config.telegramBotToken, chatId, msgId, text, buildMainMenu());
        } else if ("menu_server".equals(action)) {
            String text = "Server Control Panel\n\n"
                    + "Dashboard: " + url + "\n"
                    + "File Manager: " + url + "/files\n"
                    + "Media Player: " + url + "/media\n"
                    + "Status API: " + url + "/api/status\n"
                    + "Clients: " + RAAZSDK.getConnectedClientsCount() + " | Uptime: " + RAAZSDK.getUptimeFormatted();
            sendOrEdit(config.telegramBotToken, chatId, msgId, text, buildServerMenu());
        } else if ("srv_status".equals(action)) {
            String text = "Live Server Status\n\n"
                    + "State: " + (RAAZSDK.isRunning() ? "Running" : "Stopped") + "\n"
                    + "Local IP: " + NetworkManager.getLocalIpAddress() + "\n"
                    + "Port: " + config.serverPort + "\n"
                    + "Uptime: " + RAAZSDK.getUptimeFormatted() + "\n"
                    + "Clients: " + RAAZSDK.getConnectedClientsCount() + "\n"
                    + "Requests: " + RAAZSDK.getTotalRequestsCount() + "\n"
                    + "Device: " + Build.MANUFACTURER + " " + Build.MODEL + " (Android " + Build.VERSION.RELEASE + ")";
            sendOrEdit(config.telegramBotToken, chatId, msgId, text, buildServerMenu());
        } else if ("srv_logs".equals(action)) {
            String logs = LogManager.getLogsAsText(15);
            if (logs.length() > 3400) logs = logs.substring(0, 3400);
            sendOrEdit(config.telegramBotToken, chatId, msgId, "Live SDK Logs:\n\n" + logs, buildServerMenu());
        } else if ("srv_restart".equals(action)) {
            sendOrEdit(config.telegramBotToken, chatId, msgId, "Restarting RAAZ Always-On Server...", buildServerMenu());
            new Thread(new Runnable() {
                @Override
                public void run() {
                    sleepQuietly(700);
                    RAAZSDK.restart(context);
                }
            }).start();
        } else if ("menu_files".equals(action)) {
            String text = "Local Network File Manager\n\n"
                    + "Open in Browser (Same Wi-Fi/Hotspot):\n" + url + "/files\n\n"
                    + "Upload, Download, Stream Videos, Preview Images, Create/Delete folders directly on LAN.";
            sendOrEdit(config.telegramBotToken, chatId, msgId, text, buildFilesMenu());
        } else if ("files_list".equals(action)) {
            String listing = buildFolderSummary(StorageManager.getRootDir(context));
            sendOrEdit(config.telegramBotToken, chatId, msgId, "Storage Files:\n\n" + listing + "\nWeb UI: " + url + "/files", buildFilesMenu());
        } else if ("files_media".equals(action)) {
            String listing = buildFolderSummary(StorageManager.getMediaDir(context));
            sendOrEdit(config.telegramBotToken, chatId, msgId, "Media Folder:\n\n" + listing + "\nPlayer: " + url + "/media", buildFilesMenu());
        } else if ("menu_media".equals(action)) {
            String text = "Media & Video Control\n\n"
                    + "1. Send any Video or Photo directly in this chat -> Auto-saved & played on phone!\n"
                    + "2. Play URL: /video https://.../file.mp4\n"
                    + "3. Show Image: /image https://.../pic.jpg\n"
                    + "4. LAN Player: " + url + "/media";
            sendOrEdit(config.telegramBotToken, chatId, msgId, text, buildMediaMenu());
        } else if ("media_latest".equals(action)) {
            if (MediaManager.LAST_MEDIA_SOURCE == null || MediaManager.LAST_MEDIA_SOURCE.isEmpty()) {
                sendOrEdit(config.telegramBotToken, chatId, msgId, "No media played yet. Send a video/photo or use /video <url>", buildMediaMenu());
            } else {
                MediaManager.openMedia(context, MediaManager.LAST_MEDIA_TYPE,
                        MediaManager.LAST_MEDIA_SOURCE, MediaManager.LAST_MEDIA_TITLE, MediaManager.LAST_MEDIA_LAN_PATH);
                sendOrEdit(config.telegramBotToken, chatId, msgId, "Re-launched latest media on phone:\n" + MediaManager.LAST_MEDIA_TITLE, buildMediaMenu());
            }
        } else if ("menu_update".equals(action)) {
            File latestApk = UpdateManager.getLatestLocalApk(context);
            String text = "In-App Update System\n\n"
                    + "Current Version: v" + RAAZSDK.VERSION + "\n"
                    + "Latest Local APK: " + (latestApk != null ? latestApk.getName() + " (" + StorageManager.formatSize(latestApk.length()) + ")" : "None") + "\n\n"
                    + "Update Options:\n"
                    + "• Send any .apk file directly in Telegram chat\n"
                    + "• Or send: /update https://your-link/app.apk";
            sendOrEdit(config.telegramBotToken, chatId, msgId, text, buildUpdateMenu());
        } else if ("upd_check".equals(action)) {
            String info = UpdateManager.checkUpdateSync(context);
            sendOrEdit(config.telegramBotToken, chatId, msgId, info, buildUpdateMenu());
        } else if ("upd_install".equals(action)) {
            File latest = UpdateManager.getLatestLocalApk(context);
            String res = UpdateManager.installApk(context, latest);
            sendOrEdit(config.telegramBotToken, chatId, msgId, res, buildUpdateMenu());
        } else if ("upd_build".equals(action)) {
            String res = ConfigEngine.triggerGitHubCloudBuild(context);
            sendOrEdit(config.telegramBotToken, chatId, msgId, res, buildUpdateMenu());
        } else if ("menu_config".equals(action)) {
            String text = "Remote SDK Configuration\n\n"
                    + "Port: " + config.serverPort + "\n"
                    + "Auto-Boot: " + config.autoStartOnBoot + "\n"
                    + "Supabase: " + ConfigEngine.getLastSyncStatus() + "\n"
                    + "GitHub Repo: " + (config.githubRepo.isEmpty() ? "Not set" : config.githubRepo) + "\n"
                    + "KV Flags: " + config.remoteKvJson + "\n\n"
                    + "Manage Live:\n/setport 8080\n/setboot on\n/setkv key value\n/setgithub owner/repo build-apk.yml token";
            sendOrEdit(config.telegramBotToken, chatId, msgId, text, buildConfigMenu());
        } else if ("cfg_boot".equals(action)) {
            config.autoStartOnBoot = !config.autoStartOnBoot;
            config.save(context);
            handleAction(config, chatId, msgId, "menu_config");
        } else if ("cfg_supa".equals(action)) {
            ConfigEngine.syncRemoteConfigAsync(context);
            sendOrEdit(config.telegramBotToken, chatId, msgId, "Supabase sync triggered!\nStatus: " + ConfigEngine.getLastSyncStatus(), buildConfigMenu());
        } else {
            String help = "RAAZ SDK v" + RAAZSDK.VERSION + " Commands:\n\n"
                    + "/start - Main Interactive Panel\n"
                    + "/server - Grouped Server Controls\n"
                    + "/files - LAN File Manager\n"
                    + "/video <url> - Play Video on Phone\n"
                    + "/image <url> - Show Image on Phone\n"
                    + "/update <apk_url> - Download & Install APK\n"
                    + "/setport <port> - Change Port Live\n"
                    + "/setkv <key> <val> - Set Remote App Flag\n"
                    + "/build - Trigger Cloud APK Build\n\n"
                    + "Tip: Direct Video, Photo ya APK file bhejo — auto-handle ho jayega!";
            sendOrEdit(config.telegramBotToken, chatId, msgId, help, buildMainMenu());
        }
    }

    private void handleTelegramMediaUpload(RaazConfig config, String chatId, String fileId, String fileName, String type) {
        sendMessage(config.telegramBotToken, chatId, "Receiving " + type + ": " + fileName + "...", null);
        File out = downloadTelegramFile(config.telegramBotToken, fileId, StorageManager.getMediaDir(context), fileName);
        if (out == null) {
            sendMessage(config.telegramBotToken, chatId, "Failed to download " + type + " (Telegram Bot API max direct file limit is 20MB; for bigger files use /video <url>).", buildMediaMenu());
            return;
        }
        MediaManager.openLocalMediaFile(context, out);
        String rel = StorageManager.getRelativePath(context, out);
        String lanUrl = RAAZSDK.getLocalUrl() + "/api/download?path=" + urlEncodeSafe(rel);
        sendMessage(config.telegramBotToken, chatId,
                "Saved & Opened on Phone!\nFile: " + out.getName()
                        + "\nSize: " + StorageManager.formatSize(out.length())
                        + "\nLAN URL: " + lanUrl
                        + "\nWeb Player: " + RAAZSDK.getLocalUrl() + "/media",
                buildMediaMenu());
    }

    private void handleTelegramDocumentUpload(RaazConfig config, String chatId, String fileId, String fileName) {
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".apk")) {
            sendMessage(config.telegramBotToken, chatId, "Downloading APK Update: " + fileName + "...", null);
            File out = downloadTelegramFile(config.telegramBotToken, fileId, StorageManager.getUpdatesDir(context), fileName);
            if (out == null) {
                sendMessage(config.telegramBotToken, chatId, "APK download failed (if >20MB use /update <direct_apk_url>).", buildUpdateMenu());
                return;
            }
            String res = UpdateManager.installApk(context, out);
            sendMessage(config.telegramBotToken, chatId, res, buildUpdateMenu());
        } else if (StorageManager.isVideoFile(lower)) {
            handleTelegramMediaUpload(config, chatId, fileId, fileName, "video");
        } else if (StorageManager.isImageFile(lower)) {
            handleTelegramMediaUpload(config, chatId, fileId, fileName, "image");
        } else {
            sendMessage(config.telegramBotToken, chatId, "Saving file to LAN storage: " + fileName + "...", null);
            File out = downloadTelegramFile(config.telegramBotToken, fileId, StorageManager.getUploadsDir(context), fileName);
            if (out == null) {
                sendMessage(config.telegramBotToken, chatId, "File download failed.", buildFilesMenu());
                return;
            }
            String rel = StorageManager.getRelativePath(context, out);
            String lanUrl = RAAZSDK.getLocalUrl() + "/api/download?path=" + urlEncodeSafe(rel) + "&dl=1";
            sendMessage(config.telegramBotToken, chatId,
                    "File Saved!\nName: " + out.getName()
                            + "\nSize: " + StorageManager.formatSize(out.length())
                            + "\nLAN Link: " + lanUrl,
                    buildFilesMenu());
        }
    }

    private File downloadTelegramFile(String token, String fileId, File destDir, String fileName) {
        try {
            String metaRaw = httpGet("https://api.telegram.org/bot" + token + "/getFile?file_id=" + urlEncodeSafe(fileId));
            if (metaRaw == null) return null;
            JSONObject meta = new JSONObject(metaRaw);
            if (!meta.optBoolean("ok")) return null;
            String filePath = meta.getJSONObject("result").getString("file_path");
            String dlUrl = "https://api.telegram.org/file/bot" + token + "/" + filePath;

            File outFile = new File(destDir, StorageManager.sanitizeFileName(fileName));
            HttpURLConnection conn = (HttpURLConnection) new URL(dlUrl).openConnection();
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(60000);
            InputStream in = conn.getInputStream();
            FileOutputStream fos = new FileOutputStream(outFile);
            byte[] buf = new byte[16384];
            int len;
            while ((len = in.read(buf)) != -1) fos.write(buf, 0, len);
            fos.flush();
            fos.close();
            in.close();
            conn.disconnect();
            LogManager.log("TELEGRAM", "Downloaded: " + outFile.getName());
            return outFile;
        } catch (Exception e) {
            LogManager.log("TELEGRAM", "File download error: " + e.getMessage());
            return null;
        }
    }

    private String buildFolderSummary(File dir) {
        File[] files = dir.listFiles();
        if (files == null || files.length == 0) return "(Empty)";
        StringBuilder sb = new StringBuilder();
        int max = Math.min(files.length, 20);
        for (int i = 0; i < max; i++) {
            File f = files[i];
            sb.append(f.isDirectory() ? "[DIR] " : "• ")
                    .append(f.getName())
                    .append(f.isDirectory() ? "" : " (" + StorageManager.formatSize(f.length()) + ")")
                    .append("\n");
        }
        if (files.length > 20) sb.append("...and ").append(files.length - 20).append(" more\n");
        return sb.toString();
    }

    private JSONObject buildMainMenu() {
        return keyboard(
                row(btn("Server Panel", "menu_server"), btn("File Manager", "menu_files")),
                row(btn("Media / Video", "menu_media"), btn("App Update", "menu_update")),
                row(btn("Remote Config", "menu_config"), btn("Help", "menu_help"))
        );
    }

    private JSONObject buildServerMenu() {
        return keyboard(
                row(btn("Live Status", "srv_status"), btn("Live Logs", "srv_logs")),
                row(btn("Remote Config", "menu_config"), btn("Restart Server", "srv_restart")),
                row(btn("Back to Menu", "menu_main"))
        );
    }

    private JSONObject buildFilesMenu() {
        return keyboard(
                row(btn("List Storage", "files_list"), btn("Media Folder", "files_media")),
                row(btn("Back to Menu", "menu_main"))
        );
    }

    private JSONObject buildMediaMenu() {
        return keyboard(
                row(btn("Play Latest on Phone", "media_latest"), btn("Media Folder", "files_media")),
                row(btn("Back to Menu", "menu_main"))
        );
    }

    private JSONObject buildUpdateMenu() {
        return keyboard(
                row(btn("Check Update", "upd_check"), btn("Install Latest APK", "upd_install")),
                row(btn("Trigger Cloud Build", "upd_build"), btn("Back to Menu", "menu_main"))
        );
    }

    private JSONObject buildConfigMenu() {
        return keyboard(
                row(btn("Toggle Auto-Boot", "cfg_boot"), btn("Sync Supabase", "cfg_supa")),
                row(btn("Server Panel", "menu_server"), btn("Back to Menu", "menu_main"))
        );
    }

    private JSONObject keyboard(JSONArray... rows) {
        try {
            JSONArray arr = new JSONArray();
            for (JSONArray r : rows) arr.put(r);
            JSONObject m = new JSONObject();
            m.put("inline_keyboard", arr);
            return m;
        } catch (Exception e) {
            return null;
        }
    }

    private JSONArray row(JSONObject... buttons) {
        JSONArray r = new JSONArray();
        for (JSONObject b : buttons) r.put(b);
        return r;
    }

    private JSONObject btn(String text, String data) {
        try {
            JSONObject o = new JSONObject();
            o.put("text", text);
            o.put("callback_data", data);
            return o;
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    private void sendOrEdit(String token, String chatId, long messageId, String text, JSONObject markup) {
        if (messageId > 0) {
            boolean edited = editMessage(token, chatId, messageId, text, markup);
            if (edited) return;
        }
        sendMessage(token, chatId, text, markup);
    }

    private boolean editMessage(String token, String chatId, long messageId, String text, JSONObject markup) {
        try {
            JSONObject payload = new JSONObject();
            payload.put("chat_id", chatId);
            payload.put("message_id", messageId);
            payload.put("text", text);
            if (markup != null) payload.put("reply_markup", markup);
            int code = httpPostJson("https://api.telegram.org/bot" + token + "/editMessageText", payload.toString());
            return code >= 200 && code < 300;
        } catch (Exception e) {
            return false;
        }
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

    private void answerCallback(String token, String cbId, String toastText) {
        try {
            JSONObject payload = new JSONObject();
            payload.put("callback_query_id", cbId);
            if (toastText != null && !toastText.isEmpty()) payload.put("text", toastText);
            httpPostJson("https://api.telegram.org/bot" + token + "/answerCallbackQuery", payload.toString());
        } catch (Exception ignored) {}
    }

    private String httpGet(String urlStr) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(30000);
        try {
            int code = conn.getResponseCode();
            InputStream stream = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
            if (stream == null) return null;
            BufferedReader br = new BufferedReader(new InputStreamReader(stream));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            br.close();
            return sb.toString();
        } finally {
            conn.disconnect();
        }
    }

    private int httpPostJson(String urlStr, String json) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(12000);
        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        try {
            OutputStream os = conn.getOutputStream();
            os.write(json.getBytes(StandardCharsets.UTF_8));
            os.close();
            int code = conn.getResponseCode();
            InputStream s = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
            if (s != null) {
                BufferedReader br = new BufferedReader(new InputStreamReader(s));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
                br.close();
                if (code >= 400 && !sb.toString().contains("message is not modified")) {
                    LogManager.log("TELEGRAM", "API HTTP " + code + ": " + sb.toString());
                }
            }
            return code;
        } finally {
            conn.disconnect();
        }
    }

    private String urlEncodeSafe(String s) {
        try { return URLEncoder.encode(s, "UTF-8"); } catch (Exception e) { return s; }
    }

    private void sleepQuietly(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignored) {}
    }
}
