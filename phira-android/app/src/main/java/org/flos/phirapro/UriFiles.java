package org.flos.phirapro;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Locale;
import java.util.UUID;

/** Materialize external content:// URIs as readable local files, preserving their suffix. */
final class UriFiles {

    private static final String TAG = "PhiraPro";

    private UriFiles() {}

    static String materialize(Context context, Uri uri) {
        if (uri == null) return null;
        try {
            if ("file".equals(uri.getScheme())) {
                String path = uri.getPath();
                return path != null && new File(path).isFile() ? path : null;
            }

            String displayName = queryDisplayName(context, uri);
            String suffix = safeSuffix(displayName);
            File out = new File(context.getCacheDir(),
                    "phira-import-" + UUID.randomUUID() + suffix);

            try (InputStream in = context.getContentResolver().openInputStream(uri)) {
                if (in == null) return null;
                try (OutputStream os = new FileOutputStream(out)) {
                    byte[] buffer = new byte[64 * 1024];
                    int n;
                    while ((n = in.read(buffer)) != -1) {
                        if (n > 0) os.write(buffer, 0, n);
                    }
                    os.flush();
                }
            }
            if (!out.isFile() || out.length() == 0) {
                // Empty files are valid input for diagnostics, but should not be
                // handed to the native importer as a successful materialization.
                if (out.exists()) out.delete();
                return null;
            }
            Log.i(TAG, "Materialized external file: name=" + displayName
                    + ", bytes=" + out.length() + ", uri=" + uri);
            return out.getAbsolutePath();
        } catch (Exception e) {
            Log.w(TAG, "materialize failed: " + uri, e);
            return null;
        }
    }

    private static String queryDisplayName(Context context, Uri uri) {
        try (Cursor cursor = context.getContentResolver().query(
                uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0) return cursor.getString(index);
            }
        } catch (Exception e) {
            Log.d(TAG, "Unable to query display name for " + uri, e);
        }
        String last = uri.getLastPathSegment();
        return last == null ? "" : last;
    }

    private static String safeSuffix(String name) {
        if (name == null) return "";
        int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        String leaf = name.substring(slash + 1);
        int dot = leaf.lastIndexOf('.');
        if (dot <= 0 || dot == leaf.length() - 1) return "";
        String ext = leaf.substring(dot);
        if (ext.length() > 16) return "";
        for (int i = 1; i < ext.length(); i++) {
            char c = ext.charAt(i);
            if (!Character.isLetterOrDigit(c)) return "";
        }
        return ext.toLowerCase(Locale.ROOT);
    }
}
