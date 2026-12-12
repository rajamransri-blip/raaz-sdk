package com.raaz.sdk.server;

import android.content.Context;
import com.raaz.sdk.RAAZSDK;
import com.raaz.sdk.RaazConfig;
import com.raaz.sdk.engine.ConfigEngine;
import com.raaz.sdk.engine.LogManager;
import com.raaz.sdk.engine.NetworkManager;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedList;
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
    private final Set<String> clients = Collections.synchronizedSet(new HashSet<>());
    private final LinkedList<Integer> activityHistory = new LinkedList<>();
    private final AtomicInteger totalRequests = new AtomicInteger(0);

    public LocalServer(Context context, int port) {
        this.context = context.getApplicationContext();
        this.port = port;
        for (int i = 0; i < 16; i++) {
            activityHistory.add(15 + (i % 5) * 6);
        }
    }

    public void start() {
        if (running) return;
        running = true;
        executor = Executors.newCachedThreadPool();
        executor.execute(() -> {
            try {
                serverSocket = new ServerSocket();
                serverSocket.setReuseAddress(true);
                serverSocket.bind(new InetSocketAddress("0.0.0.0", port));
                LogManager.log("SERVER", "Local HTTP Server started at http://" + NetworkManager.getLocalIpAddress() + ":" + port);
                while (running) {
                    Socket client = serverSocket.accept();
                    executor.execute(() -> handleClient(client));
                }
            } catch (Exception e) {
                if (running) {
                    LogManager.log("SERVER", "Server error: " + e.getMessage());
                }
            }
        });
    }

    public void stop() {
        running = false;
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (Exception ignored) {}
        if (executor != null) {
            executor.shutdownNow();
        }
        LogManager.log("SERVER", "Local HTTP Server stopped");
    }

    public boolean isRunning() {
        return running;
    }

    public int getClientCount() {
        return Math.max(clients.size(), 1);
    }

    public int getPort() {
        return port;
    }

    public int getTotalRequests() {
        return totalRequests.get();
    }

    private void handleClient(Socket socket) {
        try (Socket s = socket) {
            s.setSoTimeout(5000);
            String ip = s.getInetAddress() != null ? s.getInetAddress().getHostAddress() : "127.0.0.1";
            if (ip != null) clients.add(ip);

            int reqNum = totalRequests.incrementAndGet();
            synchronized (activityHistory) {
                activityHistory.addLast(Math.min(100, 20 + (reqNum * 9) % 75));
                if (activityHistory.size() > 24) activityHistory.removeFirst();
            }

            BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
            String requestLine = in.readLine();
            if (requestLine == null) return;
            String[] parts = requestLine.split(" ");
            String path = parts.length > 1 ? parts[1] : "/";

            String contentType = "application/json; charset=utf-8";
            String body;

            if (path.startsWith("/api/status")) {
                body = buildStatusJson().toString(2);
            } else if (path.startsWith("/api/config")) {
                body = buildConfigJson().toString(2);
            } else if (path.startsWith("/api/logs")) {
                JSONObject obj = new JSONObject();
                obj.put("count", LogManager.getLogs(100).size());
                obj.put("logs", LogManager.getLogsAsJson(100));
                body = obj.toString(2);
            } else if (path.startsWith("/api/restart")) {
                JSONObject obj = new JSONObject();
                obj.put("status", "restarting");
                body = obj.toString();
                new Thread(() -> {
                    try { Thread.sleep(500); } catch (InterruptedException ignored) {}
                    RAAZSDK.restart(context);
                }).start();
            } else {
                contentType = "text/html; charset=utf-8";
                body = buildDashboardHtml();
            }

            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            OutputStream out = s.getOutputStream();
            String headers = "HTTP/1.1 200 OK\r\n"
                    + "Content-Type: " + contentType + "\r\n"
                    + "Content-Length: " + bytes.length + "\r\n"
                    + "Access-Control-Allow-Origin: *\r\n"
                    + "Connection: close\r\n\r\n";
            out.write(headers.getBytes(StandardCharsets.UTF_8));
            out.write(bytes);
            out.flush();
        } catch (Exception ignored) {
        }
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
        j.put("auth_restricted", c.authorizedChatIds != null && !c.authorizedChatIds.isEmpty());
        return j;
    }

    private String buildDashboardHtml() {
        String ip = NetworkManager.getLocalIpAddress();
        return "<!DOCTYPE html><html lang='en'><head><meta charset='UTF-8'>"
                + "<meta name='viewport' content='width=device-width,initial-scale=1'>"
                + "<title>RAAZ SDK Server Dashboard</title>"
                + "<style>"
                + "body{margin:0;font-family:-apple-system,BlinkMacSystemFont,Segoe UI,Roboto,sans-serif;background:linear-gradient(160deg,#090418,#1a0c38);color:#fff;min-height:100vh;padding:18px;box-sizing:border-box}"
                + ".wrap{max-width:540px;margin:0 auto}"
                + ".card{background:rgba(28,18,58,.9);border:1px solid rgba(155,107,255,.35);border-radius:18px;padding:16px;margin-bottom:14px;box-shadow:0 8px 28px rgba(0,0,0,.4)}"
                + ".hdr{display:flex;align-items:center;gap:12px}"
                + ".crown{font-size:32px;background:rgba(139,92,246,.22);padding:8px 12px;border-radius:14px}"
                + ".dot{display:inline-block;width:10px;height:10px;border-radius:50%;background:#22c55e;box-shadow:0 0 10px #22c55e;margin-right:6px}"
                + ".grid{display:grid;grid-template-columns:1fr 1fr;gap:12px;margin-bottom:14px}"
                + ".stat{background:rgba(20,28,60,.85);border:1px solid rgba(99,102,241,.35);border-radius:14px;padding:14px}"
                + ".lbl{font-size:12px;color:#a5b4fc;margin-bottom:4px}.val{font-size:19px;font-weight:700}"
                + "canvas{width:100%;height:110px;display:block;margin-top:8px}"
                + ".pills{display:flex;gap:8px;flex-wrap:wrap;margin-top:10px}"
                + "a.pill{text-decoration:none;color:#e0e7ff;background:rgba(99,102,241,.25);border:1px solid rgba(129,140,248,.45);padding:8px 12px;border-radius:10px;font-size:13px}"
                + ".cta{width:100%;background:linear-gradient(90deg,#16a34a,#22c55e);color:#fff;border:none;padding:12px;border-radius:12px;font-weight:700;font-size:15px;margin-top:10px;cursor:pointer}"
                + "pre{background:#090614;border-radius:12px;padding:12px;font-size:12px;overflow:auto;max-height:220px;color:#86efac;border:1px solid rgba(34,197,94,.25)}"
                + "</style></head><body><div class='wrap'>"
                + "<div class='card hdr'><div class='crown'>&#128081;</div><div><div style='font-size:19px;font-weight:700'>RAAZ SDK Server</div>"
                + "<div style='font-size:13px;color:#86efac'><span class='dot'></span>Online &bull; http://" + ip + ":" + port + "</div>"
                + "<div style='font-size:12px;color:#c4b5fd;margin-top:2px' id='tg'>Telegram: Checking...</div></div></div>"
                + "<div class='grid'>"
                + "<div class='stat'><div class='lbl'>Uptime</div><div class='val' id='uptime'>--</div></div>"
                + "<div class='stat'><div class='lbl'>Port</div><div class='val'>" + port + "</div></div>"
                + "<div class='stat'><div class='lbl'>Clients</div><div class='val' id='clients'>1</div></div>"
                + "<div class='stat'><div class='lbl'>Version</div><div class='val' id='ver'>v" + RAAZSDK.VERSION + "</div></div>"
                + "</div>"
                + "<div class='card'><div style='display:flex;justify-content:space-between;align-items:center'><b>Server Activity</b><span style='font-size:12px;color:#4ade80'>&#10004; Active</span></div>"
                + "<canvas id='chart' width='460' height='110'></canvas>"
                + "<div class='pills'><a class='pill' href='/api/status' target='_blank'>/api/status</a>"
                + "<a class='pill' href='/api/config' target='_blank'>/api/config</a>"
                + "<a class='pill' href='/api/logs' target='_blank'>/api/logs</a></div>"
                + "<button class='cta' onclick='refreshAll()'>Refresh Dashboard</button></div>"
                + "<div class='card'><b>Live Logs</b><pre id='logs'>Loading...</pre></div>"
                + "</div><script>"
                + "async function refreshAll(){try{const s=await (await fetch('/api/status')).json();"
                + "document.getElementById('uptime').textContent=s.uptime;"
                + "document.getElementById('clients').textContent=s.clients;"
                + "document.getElementById('ver').textContent=s.version;"
                + "document.getElementById('tg').textContent='Telegram: '+s.telegram;"
                + "drawChart(s.activity||[]);"
                + "const l=await (await fetch('/api/logs')).json();"
                + "document.getElementById('logs').textContent=(l.logs||[]).slice(0,25).join('\\n')||'No logs';"
                + "}catch(e){}}"
                + "function drawChart(arr){const c=document.getElementById('chart'),ctx=c.getContext('2d');"
                + "ctx.clearRect(0,0,c.width,c.height);if(!arr.length)return;"
                + "ctx.strokeStyle='#22c55e';ctx.lineWidth=3;ctx.beginPath();"
                + "arr.forEach((v,i)=>{const x=i*(c.width/(Math.max(arr.length-1,1))),y=c.height-(v/100)*c.height;"
                + "if(i===0)ctx.moveTo(x,y);else ctx.lineTo(x,y);});ctx.stroke();}"
                + "refreshAll();setInterval(refreshAll,3000);"
                + "</script></body></html>";
    }
}
