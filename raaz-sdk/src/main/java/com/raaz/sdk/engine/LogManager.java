package com.raaz.sdk.engine;

import android.util.Log;
import org.json.JSONArray;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;

public class LogManager {
    private static final int MAX_LOGS = 400;
    private static final LinkedList<String> LOGS = new LinkedList<>();
    private static final SimpleDateFormat SDF = new SimpleDateFormat("HH:mm:ss", Locale.US);

    public static synchronized void log(String tag, String message) {
        String entry = "[" + SDF.format(new Date()) + "] [" + tag + "] " + message;
        LOGS.addFirst(entry);
        while (LOGS.size() > MAX_LOGS) {
            LOGS.removeLast();
        }
        Log.i("RAAZSDK-" + tag, message);
    }

    public static synchronized List<String> getLogs(int limit) {
        List<String> out = new ArrayList<>();
        int count = 0;
        for (String s : LOGS) {
            out.add(s);
            count++;
            if (count >= limit) break;
        }
        return out;
    }

    public static synchronized String getLogsAsText(int limit) {
        StringBuilder sb = new StringBuilder();
        for (String s : getLogs(limit)) {
            sb.append(s).append("\n");
        }
        return sb.length() == 0 ? "No logs yet." : sb.toString();
    }

    public static synchronized JSONArray getLogsAsJson(int limit) {
        JSONArray arr = new JSONArray();
        for (String s : getLogs(limit)) {
            arr.put(s);
        }
        return arr;
    }

    public static synchronized void clear() {
        LOGS.clear();
        log("SYSTEM", "Logs cleared");
    }
}
