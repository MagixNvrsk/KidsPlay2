package com.magix.kidsplay;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.DocumentsContract;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Locale;

public final class MediaLibrary {
    public interface ScanListener {
        boolean isCancelled();
        void onProgress(int visited, int found);
    }

    public static final class Item {
        public final String name;
        public final String uri;
        public Item(String name, String uri) { this.name = name; this.uri = uri; }
    }

    private MediaLibrary() {}

    public static ArrayList<Item> scan(Context context, String category, String source) {
        return scan(context, category, source, null);
    }

    public static ArrayList<Item> scan(Context context, String category, String source, ScanListener listener) {
        ArrayList<Item> result = new ArrayList<Item>();
        if (source == null || source.length() == 0 || cancelled(listener)) return result;
        if (source.startsWith("content://") && Build.VERSION.SDK_INT >= 21) {
            scanTree(context, category, Uri.parse(source), result, listener);
        } else {
            scanFile(new File(source), category, result, listener, new int[] {0});
        }
        if (!cancelled(listener)) {
            Collections.sort(result, new Comparator<Item>() {
                public int compare(Item a, Item b) {
                    return a.name.toLowerCase(Locale.US).compareTo(b.name.toLowerCase(Locale.US));
                }
            });
        }
        return result;
    }

    public static boolean hasPersistedTreePermission(Context context, String source) {
        if (source == null || !source.startsWith("content://") || Build.VERSION.SDK_INT < 21) return true;
        Uri expected = Uri.parse(source);
        try {
            java.util.List<android.content.UriPermission> permissions =
                context.getContentResolver().getPersistedUriPermissions();
            for (android.content.UriPermission permission : permissions) {
                if (expected.equals(permission.getUri()) && permission.isReadPermission()) return true;
            }
        } catch (Exception ignored) { }
        return false;
    }

    private static boolean cancelled(ScanListener listener) {
        return listener != null && listener.isCancelled();
    }

    private static void report(ScanListener listener, int visited, int found) {
        if (listener != null && (visited == 1 || visited % 32 == 0)) listener.onProgress(visited, found);
    }

    private static void scanFile(File file, String category, ArrayList<Item> out,
                                 ScanListener listener, int[] visited) {
        if (cancelled(listener) || file == null || !file.exists() || !file.canRead()) return;
        visited[0]++;
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children == null) return;
            for (File child : children) {
                if (cancelled(listener)) return;
                scanFile(child, category, out, listener, visited);
            }
        } else if (accepted(file.getName(), category)) {
            out.add(new Item(file.getName(), Uri.fromFile(file).toString()));
        }
        report(listener, visited[0], out.size());
    }

    private static void scanTree(Context context, String category, Uri tree,
                                 ArrayList<Item> out, ScanListener listener) {
        try {
            String rootId = DocumentsContract.getTreeDocumentId(tree);
            scanDocument(context.getContentResolver(), tree, rootId, category, out, 0, listener, new int[] {0});
        } catch (Exception ignored) { }
    }

    private static void scanDocument(ContentResolver resolver, Uri tree, String documentId,
                                     String category, ArrayList<Item> out, int depth,
                                     ScanListener listener, int[] visited) {
        if (depth > 32 || cancelled(listener)) return;
        Cursor cursor = null;
        try {
            Uri childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, documentId);
            String[] projection = new String[] {
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE
            };
            cursor = resolver.query(childrenUri, projection, null, null, null);
            if (cursor == null) return;
            while (!cancelled(listener) && cursor.moveToNext()) {
                visited[0]++;
                String id = cursor.getString(0);
                String name = cursor.getString(1);
                String mime = cursor.getString(2);
                if (DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) {
                    scanDocument(resolver, tree, id, category, out, depth + 1, listener, visited);
                } else if (name != null && accepted(name, category)) {
                    Uri itemUri = DocumentsContract.buildDocumentUriUsingTree(tree, id);
                    out.add(new Item(name, itemUri.toString()));
                }
                report(listener, visited[0], out.size());
            }
        } catch (Exception ignored) {
        } finally {
            if (cursor != null) cursor.close();
        }
    }

    private static boolean accepted(String name, String category) {
        String n = name.toLowerCase(Locale.US);
        if ("video".equals(category))
            return ends(n, ".mp4", ".3gp", ".mkv", ".webm", ".avi");
        if ("music".equals(category))
            return ends(n, ".mp3", ".aac", ".ogg", ".wav", ".flac", ".m4a");
        return ends(n, ".jpg", ".jpeg", ".png", ".webp", ".bmp", ".gif");
    }

    private static boolean ends(String name, String... extensions) {
        for (String extension : extensions) if (name.endsWith(extension)) return true;
        return false;
    }
}
