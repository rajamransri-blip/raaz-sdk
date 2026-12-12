package com.raaz.sdk.engine;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileNotFoundException;

public class RaazFileProvider extends ContentProvider {

    public static Uri getUriForFile(Context context, File file) {
        String authority = context.getApplicationContext().getPackageName() + ".raaz.fileprovider";
        String rel = StorageManager.getRelativePath(context, file);
        return new Uri.Builder()
                .scheme("content")
                .authority(authority)
                .encodedPath("/" + Uri.encode(rel, "/"))
                .build();
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        File file = resolveUri(uri);
        if (file == null || !file.exists()) return null;

        String[] cols = projection != null ? projection : new String[]{
                OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE
        };
        String[] outCols = new String[cols.length];
        Object[] values = new Object[cols.length];
        int i = 0;
        for (String col : cols) {
            if (OpenableColumns.DISPLAY_NAME.equals(col)) {
                outCols[i] = OpenableColumns.DISPLAY_NAME;
                values[i++] = file.getName();
            } else if (OpenableColumns.SIZE.equals(col)) {
                outCols[i] = OpenableColumns.SIZE;
                values[i++] = file.length();
            }
        }
        String[] finalCols = new String[i];
        Object[] finalVals = new Object[i];
        System.arraycopy(outCols, 0, finalCols, 0, i);
        System.arraycopy(values, 0, finalVals, 0, i);

        MatrixCursor cursor = new MatrixCursor(finalCols, 1);
        cursor.addRow(finalVals);
        return cursor;
    }

    @Override
    public String getType(Uri uri) {
        File file = resolveUri(uri);
        return file != null ? StorageManager.getMimeType(file.getName()) : "application/octet-stream";
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        File file = resolveUri(uri);
        if (file == null || !file.exists()) {
            throw new FileNotFoundException("File not found for URI: " + uri);
        }
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        return 0;
    }

    private File resolveUri(Uri uri) {
        try {
            if (getContext() == null || uri == null) return null;
            String path = uri.getPath();
            if (path == null) return null;
            return StorageManager.resolveSafeFile(getContext(), path);
        } catch (Exception e) {
            return null;
        }
    }
}
