package com.magix.kidsplay;

import java.util.Locale;

/** Pure-Java extension filter shared by legacy file and SAF scanners. */
final class MediaFileFilter {
    private MediaFileFilter() {}

    static boolean accepts(String name, String category, int sdkInt) {
        if (name == null || category == null) return false;
        String normalized = name.toLowerCase(Locale.US);
        if ("video".equals(category)) {
            return endsWithAny(normalized, ".mp4", ".3gp", ".mkv", ".webm", ".avi");
        }
        if ("music".equals(category)) {
            return endsWithAny(normalized, ".mp3", ".aac", ".ogg", ".wav", ".m4a")
                || (sdkInt >= 21 && normalized.endsWith(".flac"));
        }
        if ("photos".equals(category) || "photo".equals(category)) {
            return endsWithAny(normalized, ".jpg", ".jpeg", ".png", ".webp", ".bmp", ".gif");
        }
        return false;
    }

    private static boolean endsWithAny(String value, String... extensions) {
        for (String extension : extensions) {
            if (value.endsWith(extension)) return true;
        }
        return false;
    }
}
