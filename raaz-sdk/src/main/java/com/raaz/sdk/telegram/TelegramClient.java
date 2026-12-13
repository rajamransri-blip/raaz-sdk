package com.raaz.sdk.telegram;

import android.content.Context;
import android.os.Build;
import com.raaz.sdk.RAAZSDK;
import com.raaz.sdk.RaazConfig;
import com.raaz.sdk.compiler.ApkCompilerEngine;
import com.raaz.sdk.compiler.ToolchainManager;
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
import java.io.FileInputStream;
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

    public TelegramClient(Context context) { this.context = context.getApplicationContext(); }

    public void start() {
        RaazConfig config = RaazConfig.load(context);
        if (config.telegramBotToken == null || config.telegramBotToken.isEmpty()) { STATUS = "No Token"; return; }
        if (running) return;
        running = true; STATUS = "Connecting...";
        workerPool = Executors.newCachedThreadPool();
        pollingThread = new Thread(new Runnable() { @Override public void run() { pollLoop(); } }, "RaazTelegramBot");
        pollingThread.setDaemon(true);
        pollingThread.start();
    }

    public void stop() {
        running = false; STATUS = "Stopped";
        if (pollingThread != null) pollingThread.interrupt();
        if (workerPool != null) workerPool.shutdownNow();
    }

    private void pollLoop() {
        verifyBotAndClearWebhook(RaazConfig.load(context).telegramBotToken);
        while (running) {
            final RaazConfig config = RaazConfig.load(context);
            if (config.telegramBotToken == null || config.telegramBotToken.isEmpty()) { sleepQuietly(5000); continue; }
            try {
                String allowed = URLEncoder.encode("[\"message\",\"callback_query\"]", "UTF-8");
                String apiUrl = "https://api.telegram.org/bot" + config.telegramBotToken
                        + "/getUpdates?timeout=25&offset=" + (lastUpdateId + 1) + "&allowed_updates=" + allowed;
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
                                    workerPool.execute(new Runnable() { @Override public void run() { handleUpdate(config, upd); } });
                                }
                            }
                        }
                    }
                }
            } catch (Exception e) { if (running) { STATUS = "Reconnecting..."; sleepQuietly(4000); } }
        }
    }

    private void verifyBotAndClearWebhook(String token) {
        try {
            httpGet("https://api.telegram.org/bot" + token + "/deleteWebhook?drop_pending_updates=false");
            String meResp = httpGet("https://api.telegram.org/bot" + token + "/getMe");
            if (meResp != null) {
                JSONObject root = new JSONObject(meResp);
                if (root.optBoolean("ok") && root.has("result")) {
                    BOT_USERNAME = root.getJSONObject("result").optString("username", "");
                    STATUS = "Connected (@" + BOT_USERNAME + ")";
                }
            }
        } catch (Exception ignored) {}
    }

    private void handleUpdate(RaazConfig config, JSONObject upd) {
        try {
            if (upd.has("callback_query")) {
                JSONObject cb = upd.getJSONObject("callback_query");
                String cbId = cb.optString("id", ""), data = cb.optString("data", "");
                JSONObject msgObj = cb.optJSONObject("message");
                String chatId = (msgObj != null && msgObj.has("chat"))
                        ? String.valueOf(msgObj.getJSONObject("chat").getLong("id"))
                        : String.valueOf(cb.getJSONObject("from").getLong("id"));
                long messageId = msgObj != null ? msgObj.optLong("message_id", 0) : 0;
                answerCallback(config.telegramBotToken, cbId, "OK");
                if (!SecurityEngine.isAuthorizedTelegramUser(config, chatId)) return;
                handleAction(config, chatId, messageId, data);
                return;
            }
            if (upd.has("message")) {
                JSONObject msg = upd.getJSONObject("message");
                String chatId = String.valueOf(msg.getJSONObject("chat").getLong("id"));
                if (!SecurityEngine.isAuthorizedTelegramUser(config, chatId)) { sendMessage(config.telegramBotToken, chatId, "Unauthorized.", null); return; }
                if (msg.has("video")) {
                    JSONObject v = msg.getJSONObject("video");
                    handleTelegramMediaUpload(config, chatId, v.getString("file_id"), v.optString("file_name", "tg_" + System.currentTimeMillis() + ".mp4"), "video");
                    return;
                }
                if (msg.has("photo")) {
                    JSONArray p = msg.getJSONArray("photo");
                    if (p.length() > 0) { handleTelegramMediaUpload(config, chatId, p.getJSONObject(p.length() - 1).getString("file_id"), "tg_" + System.currentTimeMillis() + ".jpg", "image"); return; }
                }
                if (msg.has("document")) {
                    JSONObject d = msg.getJSONObject("document");
                    handleTelegramDocumentUpload(config, chatId, d.getString("file_id"), d.optString("file_name", "doc_" + System.currentTimeMillis()));
                    return;
                }
                String text = msg.optString("text", "").trim();
                if (!text.isEmpty()) handleTextCommand(config, chatId, text);
            }
        } catch (Exception e) { LogManager.log("TELEGRAM", "Update error: " + e.getMessage()); }
    }

    private void handleTextCommand(RaazConfig config, String chatId, String text) {
        String[] parts = text.split("\\s+", 3);
        String cmd = parts[0].toLowerCase();
        if (cmd.equals("/start") || cmd.equals("/menu")) handleAction(config, chatId, 0, "menu_main");
        else if (cmd.equals("/server")) handleAction(config, chatId, 0, "menu_server");
        else if (cmd.equals("/compiler")) handleAction(config, chatId, 0, "menu_compiler");
        else if (cmd.equals("/setup_compiler")) {
            sendMessage(config.telegramBotToken, chatId, "Downloading API-34 compiler toolchain v" + ToolchainManager.REQUIRED_VERSION + "...", null);
            sendMessage(config.telegramBotToken, chatId, ToolchainManager.downloadAndInstallToolchain(context, parts.length >= 2 ? parts[1].trim() : ""), buildCompilerMenu());
        } else if (cmd.equals("/compile")) {
            String appName = parts.length >= 2 ? parts[1].trim() : "RaazDemoApp";
            String pkgName = parts.length >= 3 ? parts[2].trim() : "com.raaz." + appName.toLowerCase().replaceAll("[^a-z0-9]", "");
            runOnDeviceCompile(config, chatId, appName, pkgName);
        } else if (cmd.equals("/video")) {
            if (parts.length < 2) sendMessage(config.telegramBotToken, chatId, "Usage: /video https://.../video.mp4", buildMediaMenu());
            else { MediaManager.openMedia(context, "video", parts[1].trim(), "Remote Video", ""); sendMessage(config.telegramBotToken, chatId, "Playing Video URL!", buildMediaMenu()); }
        } else if (cmd.equals("/image")) {
            if (parts.length < 2) sendMessage(config.telegramBotToken, chatId, "Usage: /image https://.../pic.jpg", buildMediaMenu());
            else { MediaManager.openMedia(context, "image", parts[1].trim(), "Remote Image", ""); sendMessage(config.telegramBotToken, chatId, "Showing Image URL!", buildMediaMenu()); }
        } else if (cmd.equals("/update")) {
            if (parts.length < 2) handleAction(config, chatId, 0, "menu_update");
            else sendMessage(config.telegramBotToken, chatId, UpdateManager.downloadAndInstallApk(context, parts[1].trim(), "update_" + System.currentTimeMillis() + ".apk"), buildUpdateMenu());
        } else if (cmd.equals("/setport") && parts.length >= 2) {
            try { int p = Integer.parseInt(parts[1].trim()); if (p > 1024 && p < 65535) { config.serverPort = p; config.save(context); RAAZSDK.restart(context); sendMessage(config.telegramBotToken, chatId, "Port -> " + p, null); } } catch (Exception ignored) {}
        } else if (cmd.equals("/setkv") && parts.length >= 3) {
            config.setKv(parts[1].trim(), parts[2].trim()); config.save(context);
            sendMessage(config.telegramBotToken, chatId, "Saved KV: " + parts[1] + "=" + parts[2], buildConfigMenu());
        } else if (cmd.equals("/build")) sendMessage(config.telegramBotToken, chatId, ConfigEngine.triggerGitHubCloudBuild(context), buildUpdateMenu());
        else if (cmd.equals("/ping")) sendMessage(config.telegramBotToken, chatId, "Pong! RAAZ SDK v" + RAAZSDK.VERSION + " | Uptime: " + RAAZSDK.getUptimeFormatted(), null);
        else handleAction(config, chatId, 0, "menu_help");
    }

    private void runOnDeviceCompile(RaazConfig config, String chatId, String appName, String pkgName) {
        if (!ToolchainManager.isToolchainReady(context)) {
            sendMessage(config.telegramBotToken, chatId, "Auto-downloading API-34 toolchain v" + ToolchainManager.REQUIRED_VERSION + "...", null);
            String setupRes = ToolchainManager.downloadAndInstallToolchain(context, "");
            if (!ToolchainManager.isToolchainReady(context)) { sendMessage(config.telegramBotToken, chatId, setupRes, buildCompilerMenu()); return; }
        }
        sendMessage(config.telegramBotToken, chatId, "Compiling '" + appName + "' (" + pkgName + ") on Android...", null);
        try {
            File proj = new File(StorageManager.getProjectsDir(context), StorageManager.sanitizeFileName(appName));
            if (!new File(proj, "AndroidManifest.xml").exists()) proj = ApkCompilerEngine.createTemplateProject(context, appName, pkgName);
            ApkCompilerEngine.CompileResult cr = ApkCompilerEngine.compileProject(context, proj);
            if (cr.success && cr.signedApk != null) {
                String lanUrl = RAAZSDK.getLocalUrl() + "/api/download?path=" + urlEncodeSafe(StorageManager.getRelativePath(context, cr.signedApk)) + "&dl=1";
                UpdateManager.installApk(context, cr.signedApk);
                sendMessage(config.telegramBotToken, chatId, cr.log + "\n\nLAN APK: " + lanUrl, buildCompilerMenu());
                sendDocument(config.telegramBotToken, chatId, cr.signedApk, "Built on Android via RAAZ SDK v" + RAAZSDK.VERSION);
            } else sendMessage(config.telegramBotToken, chatId, cr.log, buildCompilerMenu());
        } catch (Exception e) { sendMessage(config.telegramBotToken, chatId, "Compile error: " + e.getMessage(), buildCompilerMenu()); }
    }

    private void handleAction(RaazConfig config, String chatId, long msgId, String action) {
        String url = RAAZSDK.getLocalUrl();
        if ("menu_main".equals(action)) {
            sendOrEdit(config.telegramBotToken, chatId, msgId, "RAAZ Always-On SDK v" + RAAZSDK.VERSION + "\nServer: " + url + "\nCompiler: " + (ToolchainManager.isToolchainReady(context) ? "READY (API 34)" : "Tap APK Compiler -> Setup"), buildMainMenu());
        } else if ("menu_server".equals(action)) {
            sendOrEdit(config.telegramBotToken, chatId, msgId, "Server Panel\nDashboard: " + url + "\nFiles: " + url + "/files\nMedia: " + url + "/media\nCompiler: " + url + "/compiler", buildServerMenu());
        } else if ("srv_status".equals(action)) {
            sendOrEdit(config.telegramBotToken, chatId, msgId, "Live Status\nIP: " + NetworkManager.getLocalIpAddress() + ":" + config.serverPort + "\nUptime: " + RAAZSDK.getUptimeFormatted() + "\nDevice: " + Build.MANUFACTURER + " " + Build.MODEL, buildServerMenu());
        } else if ("srv_logs".equals(action)) {
            String logs = LogManager.getLogsAsText(15); if (logs.length() > 3400) logs = logs.substring(0, 3400);
            sendOrEdit(config.telegramBotToken, chatId, msgId, "Live Logs:\n\n" + logs, buildServerMenu());
        } else if ("srv_restart".equals(action)) {
            sendOrEdit(config.telegramBotToken, chatId, msgId, "Restarting RAAZ Server...", buildServerMenu());
            new Thread(new Runnable() { @Override public void run() { sleepQuietly(600); RAAZSDK.restart(context); } }).start();
        } else if ("menu_compiler".equals(action)) {
            sendOrEdit(config.telegramBotToken, chatId, msgId, ToolchainManager.getStatusReport(context) + "\n\nBuild Command:\n/compile MyApp com.raaz.myapp", buildCompilerMenu());
        } else if ("comp_setup".equals(action)) {
            sendOrEdit(config.telegramBotToken, chatId, msgId, "Downloading API-34 toolchain v" + ToolchainManager.REQUIRED_VERSION + "...", buildCompilerMenu());
            sendMessage(config.telegramBotToken, chatId, ToolchainManager.downloadAndInstallToolchain(context, ""), buildCompilerMenu());
        } else if ("comp_quick".equals(action)) {
            runOnDeviceCompile(config, chatId, "RaazSampleApp", "com.raaz.sampleapp");
        } else if ("menu_files".equals(action)) {
            sendOrEdit(config.telegramBotToken, chatId, msgId, "LAN File Manager:\n" + url + "/files", buildFilesMenu());
        } else if ("files_list".equals(action)) {
            sendOrEdit(config.telegramBotToken, chatId, msgId, "Storage:\n" + buildFolderSummary(StorageManager.getRootDir(context)), buildFilesMenu());
        } else if ("files_projects".equals(action)) {
            sendOrEdit(config.telegramBotToken, chatId, msgId, "Projects:\n" + buildFolderSummary(StorageManager.getProjectsDir(context)), buildFilesMenu());
        } else if ("menu_media".equals(action)) {
            sendOrEdit(config.telegramBotToken, chatId, msgId, "Send Video/Photo directly or use /video <url> | /image <url>\nLAN: " + url + "/media", buildMediaMenu());
        } else if ("media_latest".equals(action)) {
            if (MediaManager.LAST_MEDIA_SOURCE.isEmpty()) sendOrEdit(config.telegramBotToken, chatId, msgId, "No media yet.", buildMediaMenu());
            else { MediaManager.openMedia(context, MediaManager.LAST_MEDIA_TYPE, MediaManager.LAST_MEDIA_SOURCE, MediaManager.LAST_MEDIA_TITLE, MediaManager.LAST_MEDIA_LAN_PATH); sendOrEdit(config.telegramBotToken, chatId, msgId, "Opened: " + MediaManager.LAST_MEDIA_TITLE, buildMediaMenu()); }
        } else if ("menu_update".equals(action)) {
            File l = UpdateManager.getLatestLocalApk(context);
            sendOrEdit(config.telegramBotToken, chatId, msgId, "In-App Update\nLatest: " + (l != null ? l.getName() : "None") + "\nSend .apk here or /update <url>", buildUpdateMenu());
        } else if ("upd_install".equals(action)) {
            sendOrEdit(config.telegramBotToken, chatId, msgId, UpdateManager.installApk(context, UpdateManager.getLatestLocalApk(context)), buildUpdateMenu());
        } else if ("upd_build".equals(action)) {
            sendOrEdit(config.telegramBotToken, chatId, msgId, ConfigEngine.triggerGitHubCloudBuild(context), buildUpdateMenu());
        } else if ("menu_config".equals(action)) {
            sendOrEdit(config.telegramBotToken, chatId, msgId, "Config\nPort: " + config.serverPort + "\nAuto-Boot: " + config.autoStartOnBoot + "\nKV: " + config.remoteKvJson, buildConfigMenu());
        } else if ("cfg_boot".equals(action)) {
            config.autoStartOnBoot = !config.autoStartOnBoot; config.save(context); handleAction(config, chatId, msgId, "menu_config");
        } else {
            sendOrEdit(config.telegramBotToken, chatId, msgId, "Commands: /start /server /compiler /setup_compiler /compile /video /image /update /setport /setkv", buildMainMenu());
        }
    }

    private void handleTelegramMediaUpload(RaazConfig config, String chatId, String fileId, String fileName, String type) {
        File out = downloadTelegramFile(config.telegramBotToken, fileId, StorageManager.getMediaDir(context), fileName);
        if (out == null) { sendMessage(config.telegramBotToken, chatId, "Download failed.", buildMediaMenu()); return; }
        MediaManager.openLocalMediaFile(context, out);
        sendMessage(config.telegramBotToken, chatId, "Saved & Playing: " + out.getName(), buildMediaMenu());
    }

    private void handleTelegramDocumentUpload(RaazConfig config, String chatId, String fileId, String fileName) {
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".apk")) {
            File out = downloadTelegramFile(config.telegramBotToken, fileId, StorageManager.getUpdatesDir(context), fileName);
            sendMessage(config.telegramBotToken, chatId, out != null ? UpdateManager.installApk(context, out) : "APK download failed.", buildUpdateMenu());
        } else if (StorageManager.isVideoFile(lower)) handleTelegramMediaUpload(config, chatId, fileId, fileName, "video");
        else if (StorageManager.isImageFile(lower)) handleTelegramMediaUpload(config, chatId, fileId, fileName, "image");
        else {
            File out = downloadTelegramFile(config.telegramBotToken, fileId, StorageManager.getUploadsDir(context), fileName);
            sendMessage(config.telegramBotToken, chatId, out != null ? "Saved: " + out.getName() : "Upload failed.", buildFilesMenu());
        }
    }

    private File downloadTelegramFile(String token, String fileId, File destDir, String fileName) {
        try {
            String metaRaw = httpGet("https://api.telegram.org/bot" + token + "/getFile?file_id=" + urlEncodeSafe(fileId));
            if (metaRaw == null) return null;
            JSONObject meta = new JSONObject(metaRaw);
            if (!meta.optBoolean("ok")) return null;
            String dlUrl = "https://api.telegram.org/file/bot" + token + "/" + meta.getJSONObject("result").getString("file_path");
            File outFile = new File(destDir, StorageManager.sanitizeFileName(fileName));
            HttpURLConnection conn = (HttpURLConnection) new URL(dlUrl).openConnection();
            conn.setConnectTimeout(15000); conn.setReadTimeout(60000);
            InputStream in = conn.getInputStream(); FileOutputStream fos = new FileOutputStream(outFile);
            byte[] buf = new byte[16384]; int len;
            while ((len = in.read(buf)) != -1) fos.write(buf, 0, len);
            fos.close(); in.close(); conn.disconnect();
            return outFile;
        } catch (Exception e) { return null; }
    }

    private void sendDocument(String token, String chatId, File file, String caption) {
        try {
            String b = "----Raaz" + System.currentTimeMillis();
            HttpURLConnection c = (HttpURLConnection) new URL("https://api.telegram.org/bot" + token + "/sendDocument").openConnection();
            c.setRequestMethod("POST"); c.setDoOutput(true); c.setConnectTimeout(15000); c.setReadTimeout(60000);
            c.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + b);
            OutputStream os = c.getOutputStream();
            String head = "--" + b + "\r\nContent-Disposition: form-data; name=\"chat_id\"\r\n\r\n" + chatId + "\r\n"
                    + "--" + b + "\r\nContent-Disposition: form-data; name=\"caption\"\r\n\r\n" + caption + "\r\n"
                    + "--" + b + "\r\nContent-Disposition: form-data; name=\"document\"; filename=\"" + file.getName() + "\"\r\nContent-Type: application/octet-stream\r\n\r\n";
            os.write(head.getBytes(StandardCharsets.UTF_8));
            FileInputStream fis = new FileInputStream(file); byte[] buf = new byte[16384]; int r;
            while ((r = fis.read(buf)) != -1) os.write(buf, 0, r);
            fis.close(); os.write(("\r\n--" + b + "--\r\n").getBytes(StandardCharsets.UTF_8)); os.close();
            c.getResponseCode(); c.disconnect();
        } catch (Exception ignored) {}
    }

    private String buildFolderSummary(File dir) {
        File[] files = dir.listFiles(); if (files == null || files.length == 0) return "(Empty)";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(files.length, 20); i++) sb.append(files[i].isDirectory() ? "[DIR] " : "• ").append(files[i].getName()).append("\n");
        return sb.toString();
    }

    private JSONObject buildMainMenu() { return keyboard(row(btn("Server Panel", "menu_server"), btn("APK Compiler", "menu_compiler")), row(btn("File Manager", "menu_files"), btn("Media / Video", "menu_media")), row(btn("App Update", "menu_update"), btn("Remote Config", "menu_config"))); }
    private JSONObject buildServerMenu() { return keyboard(row(btn("Live Status", "srv_status"), btn("Live Logs", "srv_logs")), row(btn("Remote Config", "menu_config"), btn("Restart", "srv_restart")), row(btn("Back", "menu_main"))); }
    private JSONObject buildCompilerMenu() { return keyboard(row(btn("Setup Toolchain", "comp_setup"), btn("Build Sample APK", "comp_quick")), row(btn("Projects", "files_projects"), btn("Back", "menu_main"))); }
    private JSONObject buildFilesMenu() { return keyboard(row(btn("List Storage", "files_list"), btn("Projects", "files_projects")), row(btn("Back", "menu_main"))); }
    private JSONObject buildMediaMenu() { return keyboard(row(btn("Play Latest", "media_latest"), btn("Back", "menu_main"))); }
    private JSONObject buildUpdateMenu() { return keyboard(row(btn("Install Latest APK", "upd_install"), btn("Cloud Build", "upd_build")), row(btn("Back", "menu_main"))); }
    private JSONObject buildConfigMenu() { return keyboard(row(btn("Toggle Auto-Boot", "cfg_boot"), btn("Back", "menu_main"))); }
    private JSONObject keyboard(JSONArray... rows) { try { JSONArray a = new JSONArray(); for (JSONArray r : rows) a.put(r); JSONObject m = new JSONObject(); m.put("inline_keyboard", a); return m; } catch (Exception e) { return null; } }
    private JSONArray row(JSONObject... bs) { JSONArray r = new JSONArray(); for (JSONObject b : bs) r.put(b); return r; }
    private JSONObject btn(String t, String d) { try { JSONObject o = new JSONObject(); o.put("text", t); o.put("callback_data", d); return o; } catch (Exception e) { return new JSONObject(); } }
    private void sendOrEdit(String t, String c, long m, String txt, JSONObject mk) { if (m > 0 && editMessage(t, c, m, txt, mk)) return; sendMessage(t, c, txt, mk); }
    private boolean editMessage(String t, String c, long m, String txt, JSONObject mk) { try { JSONObject p = new JSONObject(); p.put("chat_id", c); p.put("message_id", m); p.put("text", txt); if (mk != null) p.put("reply_markup", mk); int code = httpPostJson("https://api.telegram.org/bot" + t + "/editMessageText", p.toString()); return code >= 200 && code < 300; } catch (Exception e) { return false; } }
    private void sendMessage(String t, String c, String txt, JSONObject mk) { try { JSONObject p = new JSONObject(); p.put("chat_id", c); p.put("text", txt); if (mk != null) p.put("reply_markup", mk); httpPostJson("https://api.telegram.org/bot" + t + "/sendMessage", p.toString()); } catch (Exception ignored) {} }
    private void answerCallback(String t, String cbId, String toast) { try { JSONObject p = new JSONObject(); p.put("callback_query_id", cbId); p.put("text", toast); httpPostJson("https://api.telegram.org/bot" + t + "/answerCallbackQuery", p.toString()); } catch (Exception ignored) {} }
    private String httpGet(String u) throws Exception { HttpURLConnection c = (HttpURLConnection) new URL(u).openConnection(); c.setConnectTimeout(10000); c.setReadTimeout(30000); try { InputStream s = (c.getResponseCode() >= 200 && c.getResponseCode() < 300) ? c.getInputStream() : c.getErrorStream(); if (s == null) return null; BufferedReader br = new BufferedReader(new InputStreamReader(s)); StringBuilder sb = new StringBuilder(); String l; while ((l = br.readLine()) != null) sb.append(l); br.close(); return sb.toString(); } finally { c.disconnect(); } }
    private int httpPostJson(String u, String json) throws Exception { HttpURLConnection c = (HttpURLConnection) new URL(u).openConnection(); c.setRequestMethod("POST"); c.setDoOutput(true); c.setConnectTimeout(10000); c.setReadTimeout(12000); c.setRequestProperty("Content-Type", "application/json; charset=utf-8"); try { OutputStream os = c.getOutputStream(); os.write(json.getBytes(StandardCharsets.UTF_8)); os.close(); return c.getResponseCode(); } finally { c.disconnect(); } }
    private String urlEncodeSafe(String s) { try { return URLEncoder.encode(s, "UTF-8"); } catch (Exception e) { return s; } }
    private void sleepQuietly(long ms) { try { Thread.sleep(ms); } catch (InterruptedException ignored) {} }
}
