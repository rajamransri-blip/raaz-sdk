package com.raaz.sdk.server;

import android.content.Context;
import com.raaz.sdk.RAAZSDK;
import com.raaz.sdk.RaazConfig;
import com.raaz.sdk.engine.ConfigEngine;
import com.raaz.sdk.engine.LogManager;
import com.raaz.sdk.engine.MediaManager;
import com.raaz.sdk.engine.NetworkManager;
import com.raaz.sdk.engine.StorageManager;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class LocalServer {
    private final Context context;
    private final int port;
    private ServerSocket serverSocket;
    private volatile boolean running = false;
    private ExecutorService executor;
    private final Set<String> clients = Collections.synchronizedSet(new HashSet<String>());
    private final LinkedList<Integer> activityHistory = new LinkedList<Integer>();
    private final AtomicInteger totalRequests = new AtomicInteger(0);

    public LocalServer(Context context, int port) {
        this.context = context.getApplicationContext();
        this.port = port;
        for (int i = 0; i < 16; i++) activityHistory.add(15 + (i % 5) * 6);
    }

    public void start() {
        if (running) return;
        running = true;
        executor = Executors.newCachedThreadPool();
        executor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    serverSocket = new ServerSocket();
                    serverSocket.setReuseAddress(true);
                    serverSocket.bind(new InetSocketAddress("0.0.0.0", port));
                    LogManager.log("SERVER", "HTTP Server running at http://" + NetworkManager.getLocalIpAddress() + ":" + port);
                    while (running) {
                        final Socket client = serverSocket.accept();
                        executor.execute(new Runnable() {
                            @Override
                            public void run() {
                                handleClient(client);
                            }
                        });
                    }
                } catch (Exception e) {
                    if (running) LogManager.log("SERVER", "Server error: " + e.getMessage());
                }
            }
        });
    }

    public void stop() {
        running = false;
        try {
            if (serverSocket != null && !serverSocket.isClosed()) serverSocket.close();
        } catch (Exception ignored) {}
        if (executor != null) executor.shutdownNow();
        LogManager.log("SERVER", "HTTP Server stopped");
    }

    public boolean isRunning() { return running; }
    public int getClientCount() { return Math.max(clients.size(), 1); }
    public int getPort() { return port; }
    public int getTotalRequests() { return totalRequests.get(); }

    private void handleClient(Socket socket) {
        try {
            socket.setSoTimeout(20000);
            String ip = socket.getInetAddress() != null ? socket.getInetAddress().getHostAddress() : "127.0.0.1";
            if (ip != null) clients.add(ip);

            int reqNum = totalRequests.incrementAndGet();
            synchronized (activityHistory) {
                activityHistory.addLast(Math.min(100, 20 + (reqNum * 9) % 75));
                if (activityHistory.size() > 24) activityHistory.removeFirst();
            }

            InputStream in = socket.getInputStream();
            OutputStream out = socket.getOutputStream();

            String requestLine = readHeaderLine(in);
            if (requestLine == null || requestLine.trim().isEmpty()) {
                socket.close();
                return;
            }
            String[] parts = requestLine.split(" ");
            String method = parts.length > 0 ? parts[0].toUpperCase() : "GET";
            String rawTarget = parts.length > 1 ? parts[1] : "/";

            Map<String, String> headers = new HashMap<String, String>();
            String hLine;
            while ((hLine = readHeaderLine(in)) != null && !hLine.isEmpty()) {
                int idx = hLine.indexOf(':');
                if (idx > 0) {
                    headers.put(hLine.substring(0, idx).trim().toLowerCase(),
                            hLine.substring(idx + 1).trim());
                }
            }

            if ("OPTIONS".equals(method)) {
                sendText(out, "204 No Content", "text/plain", "");
                socket.close();
                return;
            }

            String path = rawTarget;
            String queryStr = "";
            int qIdx = rawTarget.indexOf('?');
            if (qIdx >= 0) {
                path = rawTarget.substring(0, qIdx);
                queryStr = rawTarget.substring(qIdx + 1);
            }
            Map<String, String> query = parseQuery(queryStr);

            if ("/api/status".equals(path)) {
                sendText(out, "200 OK", "application/json; charset=utf-8", buildStatusJson().toString(2));
            } else if ("/api/config".equals(path)) {
                sendText(out, "200 OK", "application/json; charset=utf-8", buildConfigJson().toString(2));
            } else if ("/api/logs".equals(path)) {
                JSONObject obj = new JSONObject();
                obj.put("count", LogManager.getLogs(100).size());
                obj.put("logs", LogManager.getLogsAsJson(100));
                sendText(out, "200 OK", "application/json; charset=utf-8", obj.toString(2));
            } else if ("/api/restart".equals(path)) {
                sendText(out, "200 OK", "application/json; charset=utf-8", "{\"status\":\"restarting\"}");
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        try { Thread.sleep(500); } catch (InterruptedException ignored) {}
                        RAAZSDK.restart(context);
                    }
                }).start();
            } else if ("/api/files".equals(path)) {
                handleListFiles(out, query.get("dir"));
            } else if ("/api/download".equals(path)) {
                handleStreamFile(out, query.get("path"), headers.get("range"), "1".equals(query.get("dl")));
            } else if ("/api/upload".equals(path) && "POST".equals(method)) {
                handleUploadFile(in, out, query.get("dir"), query.get("name"), headers.get("content-length"));
            } else if ("/api/mkdir".equals(path) && "POST".equals(method)) {
                handleMkdir(out, query.get("dir"), query.get("name"));
            } else if ("/api/delete".equals(path) && "POST".equals(method)) {
                handleDelete(out, query.get("path"));
            } else if ("/api/play".equals(path)) {
                handlePlayMediaApi(out, query.get("path"));
            } else if ("/files".equals(path)) {
                sendText(out, "200 OK", "text/html; charset=utf-8", buildFileManagerHtml());
            } else if ("/media".equals(path)) {
                sendText(out, "200 OK", "text/html; charset=utf-8", buildMediaGalleryHtml());
            } else {
                sendText(out, "200 OK", "text/html; charset=utf-8", buildDashboardHtml());
            }
        } catch (Exception e) {
            LogManager.log("SERVER", "Req error: " + e.getMessage());
        } finally {
            try { socket.close(); } catch (Exception ignored) {}
        }
    }

    private void handleListFiles(OutputStream out, String dirParam) throws Exception {
        File dir = StorageManager.resolveSafeFile(context, dirParam);
        if (!dir.exists() || !dir.isDirectory()) {
            sendText(out, "404 Not Found", "application/json", "{\"error\":\"Directory not found\"}");
            return;
        }
        File[] list = dir.listFiles();
        if (list != null) {
            Arrays.sort(list, new Comparator<File>() {
                @Override
                public int compare(File a, File b) {
                    if (a.isDirectory() != b.isDirectory()) return a.isDirectory() ? -1 : 1;
                    return a.getName().compareToIgnoreCase(b.getName());
                }
            });
        }
        JSONArray items = new JSONArray();
        if (list != null) {
            for (File f : list) {
                JSONObject o = new JSONObject();
                o.put("name", f.getName());
                o.put("path", StorageManager.getRelativePath(context, f));
                o.put("is_dir", f.isDirectory());
                o.put("size", f.isDirectory() ? 0 : f.length());
                o.put("size_str", f.isDirectory() ? "Folder" : StorageManager.formatSize(f.length()));
                o.put("mime", f.isDirectory() ? "dir" : StorageManager.getMimeType(f.getName()));
                items.put(o);
            }
        }
        JSONObject resp = new JSONObject();
        resp.put("dir", StorageManager.getRelativePath(context, dir));
        resp.put("items", items);
        sendText(out, "200 OK", "application/json; charset=utf-8", resp.toString());
    }

    private void handleUploadFile(InputStream in, OutputStream out, String dirParam, String nameParam, String contentLengthHeader) throws Exception {
        long contentLength = 0;
        try {
            contentLength = Long.parseLong(contentLengthHeader != null ? contentLengthHeader : "0");
        } catch (Exception ignored) {}
        File dir = StorageManager.resolveSafeFile(context, dirParam);
        if (!dir.exists()) dir.mkdirs();
        File target = new File(dir, StorageManager.sanitizeFileName(nameParam));

        FileOutputStream fos = new FileOutputStream(target);
        byte[] buf = new byte[16384];
        long remaining = contentLength;
        while (remaining > 0) {
            int toRead = (int) Math.min(buf.length, remaining);
            int read = in.read(buf, 0, toRead);
            if (read == -1) break;
            fos.write(buf, 0, read);
            remaining -= read;
        }
        fos.flush();
        fos.close();

        LogManager.log("FILES", "Uploaded via LAN: " + target.getName() + " (" + StorageManager.formatSize(target.length()) + ")");
        JSONObject res = new JSONObject();
        res.put("ok", true);
        res.put("path", StorageManager.getRelativePath(context, target));
        res.put("size", target.length());
        sendText(out, "200 OK", "application/json; charset=utf-8", res.toString());
    }

    private void handleMkdir(OutputStream out, String dirParam, String nameParam) throws Exception {
        File parent = StorageManager.resolveSafeFile(context, dirParam);
        File created = new File(parent, StorageManager.sanitizeFileName(nameParam));
        boolean ok = created.exists() || created.mkdirs();
        sendText(out, "200 OK", "application/json", "{\"ok\":" + ok + "}");
    }

    private void handleDelete(OutputStream out, String pathParam) throws Exception {
        File target = StorageManager.resolveSafeFile(context, pathParam);
        if (target.equals(StorageManager.getRootDir(context))) {
            sendText(out, "400 Bad Request", "application/json", "{\"error\":\"Cannot delete root\"}");
            return;
        }
        boolean ok = deleteRecursive(target);
        LogManager.log("FILES", "Deleted: " + pathParam);
        sendText(out, "200 OK", "application/json", "{\"ok\":" + ok + "}");
    }

    private void handlePlayMediaApi(OutputStream out, String pathParam) throws Exception {
        File target = StorageManager.resolveSafeFile(context, pathParam);
        if (!target.exists() || target.isDirectory()) {
            sendText(out, "404 Not Found", "application/json", "{\"error\":\"File not found\"}");
            return;
        }
        MediaManager.openLocalMediaFile(context, target);
        sendText(out, "200 OK", "application/json", "{\"ok\":true,\"playing\":\"" + target.getName() + "\"}");
    }

    private void handleStreamFile(OutputStream out, String pathParam, String rangeHeader, boolean forceDownload) throws Exception {
        File file = StorageManager.resolveSafeFile(context, pathParam);
        if (!file.exists() || file.isDirectory()) {
            sendText(out, "404 Not Found", "text/plain", "File not found");
            return;
        }
        long fileLen = file.length();
        long start = 0;
        long end = fileLen - 1;
        boolean partial = false;

        if (rangeHeader != null && rangeHeader.startsWith("bytes=")) {
            String rangeVal = rangeHeader.substring(6).trim();
            String[] bounds = rangeVal.split("-");
            try {
                if (bounds.length > 0 && !bounds[0].isEmpty()) start = Long.parseLong(bounds[0]);
                if (bounds.length > 1 && !bounds[1].isEmpty()) end = Long.parseLong(bounds[1]);
                if (end >= fileLen) end = fileLen - 1;
                if (start <= end) partial = true;
            } catch (Exception ignored) {}
        }

        long chunkLen = (end - start) + 1;
        String mime = StorageManager.getMimeType(file.getName());
        StringBuilder hdr = new StringBuilder();
        hdr.append(partial ? "HTTP/1.1 206 Partial Content\r\n" : "HTTP/1.1 200 OK\r\n");
        hdr.append("Content-Type: ").append(mime).append("\r\n");
        hdr.append("Accept-Ranges: bytes\r\n");
        hdr.append("Content-Length: ").append(chunkLen).append("\r\n");
        if (partial) {
            hdr.append("Content-Range: bytes ").append(start).append("-").append(end).append("/").append(fileLen).append("\r\n");
        }
        if (forceDownload) {
            hdr.append("Content-Disposition: attachment; filename=\"").append(file.getName()).append("\"\r\n");
        }
        hdr.append("Access-Control-Allow-Origin: *\r\nConnection: close\r\n\r\n");
        out.write(hdr.toString().getBytes(StandardCharsets.UTF_8));

        RandomAccessFile raf = new RandomAccessFile(file, "r");
        try {
            raf.seek(start);
            byte[] buf = new byte[16384];
            long remaining = chunkLen;
            while (remaining > 0) {
                int r = raf.read(buf, 0, (int) Math.min(buf.length, remaining));
                if (r == -1) break;
                out.write(buf, 0, r);
                remaining -= r;
            }
            out.flush();
        } finally {
            raf.close();
        }
    }

    private boolean deleteRecursive(File f) {
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) {
                for (File k : kids) deleteRecursive(k);
            }
        }
        return f.delete();
    }

    private String readHeaderLine(InputStream in) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        int prev = -1;
        int curr;
        while ((curr = in.read()) != -1) {
            if (curr == '\n') {
                byte[] bytes = baos.toByteArray();
                int len = bytes.length;
                if (len > 0 && bytes[len - 1] == '\r') len--;
                return new String(bytes, 0, len, StandardCharsets.UTF_8);
            }
            baos.write(curr);
            prev = curr;
        }
        if (baos.size() == 0 && prev == -1) return null;
        return new String(baos.toByteArray(), StandardCharsets.UTF_8);
    }

    private Map<String, String> parseQuery(String q) {
        Map<String, String> map = new HashMap<String, String>();
        if (q == null || q.isEmpty()) return map;
        String[] pairs = q.split("&");
        for (String p : pairs) {
            int eq = p.indexOf('=');
            try {
                if (eq > 0) {
                    String k = URLDecoder.decode(p.substring(0, eq), "UTF-8");
                    String v = URLDecoder.decode(p.substring(eq + 1), "UTF-8");
                    map.put(k, v);
                }
            } catch (Exception ignored) {}
        }
        return map;
    }

    private void sendText(OutputStream out, String status, String contentType, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        String headers = "HTTP/1.1 " + status + "\r\n"
                + "Content-Type: " + contentType + "\r\n"
                + "Content-Length: " + bytes.length + "\r\n"
                + "Access-Control-Allow-Origin: *\r\n"
                + "Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n"
                + "Connection: close\r\n\r\n";
        out.write(headers.getBytes(StandardCharsets.UTF_8));
        out.write(bytes);
        out.flush();
    }

    private JSONObject buildStatusJson() throws Exception {
        JSONObject j = new JSONObject();
        j.put("sdk", "RAAZ Always-On SDK");
        j.put("status", "Online");
        j.put("server", running ? "Running" : "Stopped");
        j.put("telegram", RAAZSDK.getTelegramStatus());
        j.put("bot_username", RAAZSDK.getBotUsername());
        j.put("local_ip", NetworkManager.getLocalIpAddress());
        j.put("port", port);
        j.put("uptime", RAAZSDK.getUptimeFormatted());
        j.put("clients", getClientCount());
        j.put("requests", totalRequests.get());
        j.put("version", "v" + RAAZSDK.VERSION);
        JSONArray act = new JSONArray();
        synchronized (activityHistory) {
            for (Integer v : activityHistory) act.put(v);
        }
        j.put("activity", act);
        return j;
    }

    private JSONObject buildConfigJson() throws Exception {
        RaazConfig c = RaazConfig.load(context);
        JSONObject j = new JSONObject();
        j.put("port", c.serverPort);
        j.put("auto_start_on_boot", c.autoStartOnBoot);
        j.put("telegram_configured", c.telegramBotToken != null && !c.telegramBotToken.isEmpty());
        j.put("supabase_sync", ConfigEngine.getLastSyncStatus());
        j.put("github_repo", c.githubRepo);
        j.put("remote_kv", new JSONObject(c.remoteKvJson != null ? c.remoteKvJson : "{}"));
        return j;
    }

    private String buildDashboardHtml() {
        String ip = NetworkManager.getLocalIpAddress();
        return "<!DOCTYPE html><html><head><meta charset='UTF-8'><meta name='viewport' content='width=device-width,initial-scale=1'>"
                + "<title>RAAZ SDK Server</title><style>"
                + "body{margin:0;font-family:-apple-system,Segoe UI,Roboto,sans-serif;background:linear-gradient(160deg,#090418,#1a0c38);color:#fff;min-height:100vh;padding:16px;box-sizing:border-box}"
                + ".wrap{max-width:600px;margin:0 auto}.card{background:rgba(28,18,58,.92);border:1px solid rgba(168,85,247,.4);border-radius:18px;padding:16px;margin-bottom:14px}"
                + ".nav{display:flex;gap:8px;margin-bottom:14px}.nav a{flex:1;text-align:center;text-decoration:none;color:#fff;background:rgba(124,58,237,.3);border:1px solid rgba(168,85,247,.5);padding:10px;border-radius:12px;font-weight:700;font-size:13px}"
                + ".nav a.active{background:linear-gradient(90deg,#7c3aed,#38bdf8)}"
                + ".grid{display:grid;grid-template-columns:1fr 1fr;gap:10px;margin-bottom:14px}"
                + ".stat{background:rgba(17,24,58,.85);border:1px solid rgba(56,189,248,.35);border-radius:14px;padding:12px}"
                + ".lbl{font-size:12px;color:#a5b4fc}.val{font-size:18px;font-weight:700;margin-top:3px}"
                + "canvas{width:100%;height:100px;display:block;margin-top:8px}"
                + "pre{background:#070412;border-radius:12px;padding:12px;font-size:11px;overflow:auto;max-height:200px;color:#86efac;border:1px solid rgba(34,197,94,.25)}"
                + "</style></head><body><div class='wrap'>"
                + "<div class='nav'><a class='active' href='/'>Dashboard</a><a href='/files'>File Manager</a><a href='/media'>Media Player</a></div>"
                + "<div class='card'><div style='font-size:20px;font-weight:800'>&#128081; RAAZ SDK Server v" + RAAZSDK.VERSION + "</div>"
                + "<div style='color:#4ade80;font-size:13px;margin-top:4px'>Online &bull; http://" + ip + ":" + port + "</div>"
                + "<div id='tg' style='color:#38bdf8;font-size:12px;margin-top:3px'>Telegram: Loading...</div></div>"
                + "<div class='grid'>"
                + "<div class='stat'><div class='lbl'>Uptime</div><div class='val' id='uptime'>--</div></div>"
                + "<div class='stat'><div class='lbl'>Port</div><div class='val'>" + port + "</div></div>"
                + "<div class='stat'><div class='lbl'>Clients</div><div class='val' id='clients'>1</div></div>"
                + "<div class='stat'><div class='lbl'>Requests</div><div class='val' id='reqs'>0</div></div></div>"
                + "<div class='card'><b>Server Activity</b><canvas id='chart' width='500' height='100'></canvas></div>"
                + "<div class='card'><b>Live Logs</b><pre id='logs'>Loading...</pre></div></div><script>"
                + "async function poll(){try{const s=await(await fetch('/api/status')).json();"
                + "uptime.textContent=s.uptime;clients.textContent=s.clients;reqs.textContent=s.requests;tg.textContent='Telegram: '+s.telegram;"
                + "const a=s.activity||[],c=chart,x=c.getContext('2d');x.clearRect(0,0,c.width,c.height);x.strokeStyle='#22c55e';x.lineWidth=3;x.beginPath();"
                + "a.forEach((v,i)=>{const px=i*(c.width/Math.max(a.length-1,1)),py=c.height-(v/100)*c.height;i?x.lineTo(px,py):x.moveTo(px,py)});x.stroke();"
                + "const l=await(await fetch('/api/logs')).json();logs.textContent=(l.logs||[]).slice(0,25).join('\\n')||'No logs';}catch(e){}}"
                + "poll();setInterval(poll,2000);</script></body></html>";
    }

    private String buildFileManagerHtml() {
        return "<!DOCTYPE html><html><head><meta charset='UTF-8'><meta name='viewport' content='width=device-width,initial-scale=1'>"
                + "<title>RAAZ LAN File Manager</title><style>"
                + "body{margin:0;font-family:-apple-system,Segoe UI,Roboto,sans-serif;background:linear-gradient(160deg,#090418,#1a0c38);color:#fff;min-height:100vh;padding:16px;box-sizing:border-box}"
                + ".wrap{max-width:720px;margin:0 auto}.nav{display:flex;gap:8px;margin-bottom:14px}"
                + ".nav a{flex:1;text-align:center;text-decoration:none;color:#fff;background:rgba(124,58,237,.3);border:1px solid rgba(168,85,247,.5);padding:10px;border-radius:12px;font-weight:700;font-size:13px}"
                + ".nav a.active{background:linear-gradient(90deg,#7c3aed,#38bdf8)}"
                + ".card{background:rgba(28,18,58,.92);border:1px solid rgba(168,85,247,.4);border-radius:18px;padding:14px;margin-bottom:12px}"
                + ".bar{display:flex;gap:8px;flex-wrap:wrap;align-items:center}"
                + "button,.btn{background:linear-gradient(90deg,#7c3aed,#6366f1);color:#fff;border:none;padding:9px 13px;border-radius:10px;font-weight:700;cursor:pointer;font-size:12px;text-decoration:none}"
                + ".btn-g{background:#16a34a}.btn-r{background:#dc2626}.btn-c{background:#0284c7}"
                + ".row{display:flex;align-items:center;justify-content:space-between;gap:10px;padding:10px;border-bottom:1px solid rgba(255,255,255,.08)}"
                + ".row:last-child{border-bottom:none}.name{font-weight:600;word-break:break-all;cursor:pointer}.meta{font-size:11px;color:#a5b4fc}"
                + ".acts{display:flex;gap:6px;flex-shrink:0}#status{font-size:12px;color:#4ade80;margin-top:8px}"
                + "</style></head><body><div class='wrap'>"
                + "<div class='nav'><a href='/'>Dashboard</a><a class='active' href='/files'>File Manager</a><a href='/media'>Media Player</a></div>"
                + "<div class='card'><div style='font-size:17px;font-weight:800;margin-bottom:8px'>&#128193; LAN File Manager</div>"
                + "<div class='bar'><button onclick='goUp()'>&#11014; Up</button>"
                + "<input type='file' id='fpick' style='max-width:190px;color:#cbd5e1'>"
                + "<button class='btn-g' onclick='uploadFile()'>Upload</button>"
                + "<button class='btn-c' onclick='makeFolder()'>+ Folder</button></div>"
                + "<div id='cwd' style='margin-top:8px;font-family:monospace;color:#38bdf8;font-size:12px'>/</div>"
                + "<div id='status'></div></div>"
                + "<div class='card' id='list'>Loading...</div></div><script>"
                + "let curDir='';"
                + "async function loadDir(d){curDir=d||'';cwd.textContent='/'+curDir;"
                + "const r=await(await fetch('/api/files?dir='+encodeURIComponent(curDir))).json();"
                + "if(!r.items||!r.items.length){list.innerHTML='<div style=\"color:#94a3b8;padding:12px\">Empty folder</div>';return;}"
                + "list.innerHTML=r.items.map(it=>{const p=encodeURIComponent(it.path);"
                + "if(it.is_dir)return `<div class='row'><div class='name' onclick=\"loadDir('${it.path}')\">&#128193; ${it.name}<div class='meta'>Folder</div></div>"
                + "<div class='acts'><button class='btn-r' onclick=\"delItem('${it.path}')\">Del</button></div></div>`;"
                + "const isMed=/\\.(mp4|mkv|webm|jpg|jpeg|png|webp|gif)$/i.test(it.name);"
                + "return `<div class='row'><div><div class='name'>&#128196; ${it.name}</div><div class='meta'>${it.size_str}</div></div>"
                + "<div class='acts'>${isMed?`<button class='btn-c' onclick=\"playOnPhone('${it.path}')\">Play Phone</button>`:''}"
                + "<a class='btn btn-g' href='/api/download?path=${p}&dl=1'>DL</a>"
                + "<button class='btn-r' onclick=\"delItem('${it.path}')\">Del</button></div></div>`;}).join('');}"
                + "function goUp(){if(!curDir)return;const i=curDir.lastIndexOf('/');loadDir(i>=0?curDir.substring(0,i):'');}"
                + "async function uploadFile(){const f=fpick.files[0];if(!f){alert('Select a file first');return;}"
                + "status.textContent='Uploading '+f.name+'...';"
                + "await fetch('/api/upload?dir='+encodeURIComponent(curDir)+'&name='+encodeURIComponent(f.name),{method:'POST',body:f});"
                + "status.textContent='Uploaded '+f.name+'!';fpick.value='';loadDir(curDir);}"
                + "async function makeFolder(){const n=prompt('New folder name:');if(!n)return;"
                + "await fetch('/api/mkdir?dir='+encodeURIComponent(curDir)+'&name='+encodeURIComponent(n),{method:'POST'});loadDir(curDir);}"
                + "async function delItem(p){if(!confirm('Delete '+p+'?'))return;"
                + "await fetch('/api/delete?path='+encodeURIComponent(p),{method:'POST'});loadDir(curDir);}"
                + "async function playOnPhone(p){await fetch('/api/play?path='+encodeURIComponent(p));status.textContent='Launched on phone: '+p;}"
                + "loadDir('');</script></body></html>";
    }

    private String buildMediaGalleryHtml() {
        return "<!DOCTYPE html><html><head><meta charset='UTF-8'><meta name='viewport' content='width=device-width,initial-scale=1'>"
                + "<title>RAAZ Media Player</title><style>"
                + "body{margin:0;font-family:-apple-system,Segoe UI,Roboto,sans-serif;background:linear-gradient(160deg,#090418,#1a0c38);color:#fff;min-height:100vh;padding:16px;box-sizing:border-box}"
                + ".wrap{max-width:720px;margin:0 auto}.nav{display:flex;gap:8px;margin-bottom:14px}"
                + ".nav a{flex:1;text-align:center;text-decoration:none;color:#fff;background:rgba(124,58,237,.3);border:1px solid rgba(168,85,247,.5);padding:10px;border-radius:12px;font-weight:700;font-size:13px}"
                + ".nav a.active{background:linear-gradient(90deg,#7c3aed,#38bdf8)}"
                + ".card{background:rgba(28,18,58,.92);border:1px solid rgba(168,85,247,.4);border-radius:18px;padding:14px;margin-bottom:14px}"
                + "video,img{width:100%;max-height:360px;border-radius:12px;background:#000;object-fit:contain}"
                + ".item{display:flex;justify-content:space-between;align-items:center;padding:8px 0;border-bottom:1px solid rgba(255,255,255,.08)}"
                + "button{background:#7c3aed;color:#fff;border:none;padding:7px 12px;border-radius:8px;font-weight:700;cursor:pointer;font-size:12px}"
                + "</style></head><body><div class='wrap'>"
                + "<div class='nav'><a href='/'>Dashboard</a><a href='/files'>File Manager</a><a class='active' href='/media'>Media Player</a></div>"
                + "<div class='card'><div style='font-weight:800;margin-bottom:8px'>&#127916; LAN Media Player</div><div id='stage' style='color:#94a3b8'>Select a video or image below</div></div>"
                + "<div class='card'><b>Saved Media (Telegram + LAN)</b><div id='mlist'>Loading...</div></div></div><script>"
                + "async function loadMedia(){const r=await(await fetch('/api/files?dir=media')).json();"
                + "if(!r.items||!r.items.length){mlist.innerHTML='<div style=\"color:#94a3b8;padding:10px\">No media yet. Send any video or photo to Telegram Bot!</div>';return;}"
                + "mlist.innerHTML=r.items.map(it=>`<div class='item'><span>${it.name} <small style='color:#a5b4fc'>(${it.size_str})</small></span>"
                + "<div style='display:flex;gap:6px'><button onclick=\"playWeb('${it.path}','${it.mime}')\">Play Web</button>"
                + "<button style='background:#16a34a' onclick=\"fetch('/api/play?path='+encodeURIComponent('${it.path}'))\">Phone</button></div></div>`).join('');}"
                + "function playWeb(p,m){const u='/api/download?path='+encodeURIComponent(p);"
                + "stage.innerHTML=m.startsWith('video/')?`<video controls autoplay src='${u}'></video>`:`<img src='${u}'/>`;}"
                + "loadMedia();</script></body></html>";
    }
}
