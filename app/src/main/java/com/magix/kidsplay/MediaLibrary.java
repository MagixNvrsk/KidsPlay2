package com.magix.kidsplay;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Locale;

public final class MediaLibrary {
    public static final class Item {
        public final String name;
        public final String uri;
        public Item(String name, String uri) { this.name = name; this.uri = uri; }
    }

    private MediaLibrary() {}

    public static ArrayList<Item> scan(Context context, String category, String source) {
        ArrayList<Item> result = new ArrayList<Item>();
        if (source == null || source.length() == 0) return result;
        if (source.startsWith("content://") && Build.VERSION.SDK_INT >= 19) {
            scanTree(context, category, Uri.parse(source), result);
        } else {
            scanFile(new File(source), category, result);
        }
        Collections.sort(result, new Comparator<Item>() {
            public int compare(Item a, Item b) {
                return a.name.toLowerCase(Locale.US).compareTo(b.name.toLowerCase(Locale.US));
            }
        });
        return result;
    }

    private static void scanFile(File file, String category, ArrayList<Item> out) {
        if (file == null || !file.exists() || !file.canRead()) return;
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children == null) return;
            for (File child : children) scanFile(child, category, out);
        } else if (accepted(file.getName(), category)) {
            out.add(new Item(file.getName(), Uri.fromFile(file).toString()));
        }
    }

    private static void scanTree(Context context, String category, Uri tree, ArrayList<Item> out) {
        try {
            String rootId = DocumentsContract.getTreeDocumentId(tree);
            scanDocument(context.getContentResolver(), tree, rootId, category, out, 0);
        } catch (Exception ignored) { }
    }

    private static void scanDocument(ContentResolver resolver, Uri tree, String documentId,
                                     String category, ArrayList<Item> out, int depth) {
        if (depth > 32) return;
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
            while (cursor.moveToNext()) {
                String id = cursor.getString(0);
                String name = cursor.getString(1);
                String mime = cursor.getString(2);
                if (DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) {
                    scanDocument(resolver, tree, id, category, out, depth + 1);
                } else if (name != null && accepted(name, category)) {
                    Uri itemUri = DocumentsContract.buildDocumentUriUsingTree(tree, id);
                    out.add(new Item(name, itemUri.toString()));
                }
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
