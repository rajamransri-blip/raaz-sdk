package com.raaz.sdk.engine;

import android.content.Context;
import com.raaz.sdk.RAAZSDK;
import com.raaz.sdk.RaazConfig;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class UpdateManager {
    public static String checkUpdateSync(Context context) {
        RaazConfig config = RaazConfig.load(context);
        if (config.updateManifestUrl == null || config.updateManifestUrl.isEmpty()) {
            return "Current Version: v" + RAAZSDK.VERSION + "\nStatus: Up to date.";
        }
        HttpURLConnection conn = null;
        try {
            URL url = new URL(config.updateManifestUrl);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            int code = conn.getResponseCode();
            if (code >= 200 && code < 300) {
                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
                br.close();
                JSONObject json = new JSONObject(sb.toString());
                String latest = json.optString("version", RAAZSDK.VERSION);
                String downloadUrl = json.optString("download_url", "");
                if (!latest.equals(RAAZSDK.VERSION)) {
                    return "Update Available: v" + latest + "\nCurrent: v" + RAAZSDK.VERSION + "\nDownload: " + downloadUrl;
                }
                return "Up to date! Running latest v" + RAAZSDK.VERSION;
            }
            return "Update check failed (HTTP " + code + ")";
        } catch (Exception e) {
            return "Update check error: " + e.getMessage();
        } finally {
            if (conn != null) conn.disconnect();
        }
    }
}
