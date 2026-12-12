package com.raaz.sdk.engine;

import android.content.Context;
import java.io.File;
import java.io.IOException;
import java.util.Locale;

public class StorageManager {
    public static File getRootDir(Context context) {
        File base = context.getApplicationContext().getExternalFilesDir(null);
        if (base == null) base = context.getApplicationContext().getFilesDir();
        File root = new File(base, "raaz_storage");
        if (!root.exists()) root.mkdirs();
        ensureSubDir(root, "media");
        ensureSubDir(root, "updates");
        ensureSubDir(root, "uploads");
        ensureSubDir(root, "projects");
        return root;
    }

    public static File getMediaDir(Context context) { return ensureSubDir(getRootDir(context), "media"); }
    public static File getUpdatesDir(Context context) { return ensureSubDir(getRootDir(context), "updates"); }
    public static File getUploadsDir(Context context) { return ensureSubDir(getRootDir(context), "uploads"); }
    public static File getProjectsDir(Context context) { return ensureSubDir(getRootDir(context), "projects"); }

    // Internal private dir for DEX jars (supports read-only chmod for Android 14/15 dalvikvm)
    public static File getToolchainDir(Context context) {
        File dir = new File(context.getApplicationContext().getFilesDir(), "raaz_toolchain");
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    private static File ensureSubDir(File parent, String name) {
        File dir = new File(parent, name);
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    public static File resolveSafeFile(Context context, String relativePath) throws IOException {
        File root = getRootDir(context);
        String clean = relativePath == null ? "" : relativePath.replace("\\", "/");
        while (clean.startsWith("/")) clean = clean.substring(1);
        File target = clean.isEmpty() ? root : new File(root, clean);
        String rootCanon = root.getCanonicalPath();
        String targetCanon = target.getCanonicalPath();
        if (!targetCanon.equals(rootCanon) && !targetCanon.startsWith(rootCanon + File.separator)) {
            throw new SecurityException("Blocked path traversal: " + relativePath);
        }
        return target;
    }

    public static String getRelativePath(Context context, File file) {
        try {
            String rootCanon = getRootDir(context).getCanonicalPath();
            String fileCanon = file.getCanonicalPath();
            if (fileCanon.equals(rootCanon)) return "";
            if (fileCanon.startsWith(rootCanon + File.separator)) {
                return fileCanon.substring(rootCanon.length() + 1).replace("\\", "/");
            }
        } catch (Exception ignored) {}
        return file.getName();
    }

    public static String sanitizeFileName(String name) {
        if (name == null || name.trim().isEmpty()) return "file_" + System.currentTimeMillis();
        String clean = name.replace("\\", "_").replace("/", "_").replace("..", "_").trim();
        return clean.isEmpty() ? "file_" + System.currentTimeMillis() : clean;
    }

    public static String getMimeType(String name) {
        String lower = name == null ? "" : name.toLowerCase(Locale.US);
        if (lower.endsWith(".mp4")) return "video/mp4";
        if (lower.endsWith(".webm")) return "video/webm";
        if (lower.endsWith(".mkv")) return "video/x-matroska";
        if (lower.endsWith(".3gp")) return "video/3gpp";
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".gif")) return "image/gif";
        if (lower.endsWith(".webp")) return "image/webp";
        if (lower.endsWith(".apk")) return "application/vnd.android.package-archive";
        if (lower.endsWith(".json")) return "application/json";
        if (lower.endsWith(".java") || lower.endsWith(".xml") || lower.endsWith(".txt") || lower.endsWith(".log")) return "text/plain; charset=utf-8";
        if (lower.endsWith(".html")) return "text/html; charset=utf-8";
        if (lower.endsWith(".pdf")) return "application/pdf";
        if (lower.endsWith(".zip") || lower.endsWith(".jar")) return "application/zip";
        return "application/octet-stream";
    }

    public static boolean isVideoFile(String name) {
        String lower = name == null ? "" : name.toLowerCase(Locale.US);
        return lower.endsWith(".mp4") || lower.endsWith(".mkv") || lower.endsWith(".webm")
                || lower.endsWith(".3gp") || lower.endsWith(".mov");
    }

    public static boolean isImageFile(String name) {
        String lower = name == null ? "" : name.toLowerCase(Locale.US);
        return lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png")
                || lower.endsWith(".webp") || lower.endsWith(".gif");
    }

    public static String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        double kb = bytes / 1024.0;
        if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb);
        double mb = kb / 1024.0;
        if (mb < 1024) return String.format(Locale.US, "%.2f MB", mb);
        return String.format(Locale.US, "%.2f GB", mb / 1024.0);
    }
}
