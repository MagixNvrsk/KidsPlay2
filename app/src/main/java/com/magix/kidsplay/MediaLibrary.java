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

    public static final class ScanResult {
        public final ArrayList<Item> items;
        public final boolean complete;
        public final boolean cancelled;

        private ScanResult(ArrayList<Item> items, boolean complete, boolean cancelled) {
            this.items = items;
            this.complete = complete;
            this.cancelled = cancelled;
        }
    }

    private static final class ScanState {
        boolean complete = true;
        boolean cancelled;
        int visited;
        final ScanGuard guard = new ScanGuard();
    }

    private MediaLibrary() {}

    // Compatibility wrapper for callers that only need the discovered items.
    public static ArrayList<Item> scan(Context context, String category, String source) {
        return scanChecked(context, category, source, null).items;
    }

    public static ArrayList<Item> scan(Context context, String category, String source, ScanListener listener) {
        return scanChecked(context, category, source, listener).items;
    }

    public static ScanResult scanChecked(Context context, String category, String source, ScanListener listener) {
        ArrayList<Item> result = new ArrayList<Item>();
        ScanState state = new ScanState();
        if (source == null || source.length() == 0) {
            state.complete = false;
            return new ScanResult(result, false, false);
        }
        if (cancelled(listener)) {
            state.cancelled = true;
            return new ScanResult(result, false, true);
        }
        try {
            if (source.startsWith("content://") && Build.VERSION.SDK_INT >= 21) {
                if (!hasPersistedTreePermission(context, source)) {
                    state.complete = false;
                } else {
                    scanTree(context, category, Uri.parse(source), result, listener, state);
                    if (!cancelled(listener) && !hasPersistedTreePermission(context, source)) {
                        state.complete = false;
                    }
                }
            } else {
                scanFile(new File(source), category, result, listener, state, 0);
            }
        } catch (SecurityException denied) {
            state.complete = false;
        } catch (Exception failure) {
            state.complete = false;
        }
        state.cancelled = cancelled(listener);
        if (state.cancelled) state.complete = false;
        if (state.complete) {
            Collections.sort(result, new Comparator<Item>() {
                public int compare(Item a, Item b) {
                    return a.name.toLowerCase(Locale.US).compareTo(b.name.toLowerCase(Locale.US));
                }
            });
        }
        return new ScanResult(result, state.complete, state.cancelled);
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
                                 ScanListener listener, ScanState state, int depth) {
        if (cancelled(listener)) {
            state.cancelled = true;
            return;
        }
        if (file == null || !file.exists() || !file.canRead()) {
            state.complete = false;
            return;
        }
        state.visited++;
        try {
            if (file.isDirectory()) {
                if (!ScanGuard.isDepthAllowed(depth)) {
                    state.complete = false;
                    return;
                }
                String canonicalPath = file.getCanonicalPath();
                if (!state.guard.markDirectoryVisited("file:" + canonicalPath)) return;
                File[] children = file.listFiles();
                if (children == null) {
                    state.complete = false;
                    return;
                }
                for (File child : children) {
                    if (cancelled(listener)) {
                        state.cancelled = true;
                        return;
                    }
                    scanFile(child, category, out, listener, state, depth + 1);
                    if (!state.complete || state.cancelled) return;
                }
            } else if (accepted(file.getName(), category)) {
                out.add(new Item(file.getName(), Uri.fromFile(file).toString()));
            }
        } catch (Exception failure) {
            state.complete = false;
        }
        report(listener, state.visited, out.size());
    }

    private static void scanTree(Context context, String category, Uri tree,
                                 ArrayList<Item> out, ScanListener listener, ScanState state) {
        try {
            String rootId = DocumentsContract.getTreeDocumentId(tree);
            scanDocument(context.getContentResolver(), tree, rootId, category, out, 0, listener, state);
        } catch (Exception failure) {
            state.complete = false;
        }
    }

    private static void scanDocument(ContentResolver resolver, Uri tree, String documentId,
                                     String category, ArrayList<Item> out, int depth,
                                     ScanListener listener, ScanState state) {
        if (cancelled(listener)) {
            state.cancelled = true;
            return;
        }
        if (!ScanGuard.isDepthAllowed(depth)) {
            state.complete = false;
            return;
        }
        if (!state.guard.markDirectoryVisited("saf:" + documentId)) return;
        Cursor cursor = null;
        try {
            Uri childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, documentId);
            String[] projection = new String[] {
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE
            };
            cursor = resolver.query(childrenUri, projection, null, null, null);
            if (cursor == null) {
                state.complete = false;
                return;
            }
            while (!cancelled(listener) && cursor.moveToNext()) {
                state.visited++;
                String id = cursor.getString(0);
                String name = cursor.getString(1);
                String mime = cursor.getString(2);
                if (DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) {
                    scanDocument(resolver, tree, id, category, out, depth + 1, listener, state);
                    if (!state.complete || state.cancelled) return;
                } else if (name != null && accepted(name, category)) {
                    Uri itemUri = DocumentsContract.buildDocumentUriUsingTree(tree, id);
                    out.add(new Item(name, itemUri.toString()));
                }
                report(listener, state.visited, out.size());
            }
            if (cancelled(listener)) state.cancelled = true;
        } catch (Exception failure) {
            state.complete = false;
        } finally {
            if (cursor != null) {
                try { cursor.close(); }
                catch (Exception closeFailure) { state.complete = false; }
            }
        }
    }

    private static boolean accepted(String name, String category) {
        return MediaFileFilter.accepts(name, category, Build.VERSION.SDK_INT);
    }
}
