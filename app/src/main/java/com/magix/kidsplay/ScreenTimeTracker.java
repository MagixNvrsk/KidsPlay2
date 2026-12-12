package com.magix.kidsplay;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class ScreenTimeTracker {
    private static final String PREFS = "kidsplay_parent";
    private static long startedAt = 0L;
    private ScreenTimeTracker() {}

    private static String today() {
        return new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date());
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static void resetIfNewDay(SharedPreferences p) {
        String day = today();
        if (!day.equals(p.getString("screen_day", ""))) {
            p.edit().putString("screen_day", day).putLong("spent_today_ms", 0L).putInt("bonus_minutes_today", 0).commit();
            if (startedAt != 0L) startedAt = SystemClock.elapsedRealtime();
        }
    }

    public static synchronized boolean start(Context context) {
        SharedPreferences p = prefs(context);
        resetIfNewDay(p);
        int limit = p.getInt("daily_limit", 0);
        if (limit <= 0) { startedAt = SystemClock.elapsedRealtime(); return true; }
        limit += p.getInt("bonus_minutes_today", 0);
        if (p.getLong("spent_today_ms", 0L) >= limit * 60000L) return false;
        startedAt = SystemClock.elapsedRealtime();
        return true;
    }

    public static synchronized void stop(Context context) {
        if (startedAt == 0L) return;
        SharedPreferences p = prefs(context);
        resetIfNewDay(p);
        long elapsed = Math.max(0L, SystemClock.elapsedRealtime() - startedAt);
        startedAt = 0L;
        p.edit().putLong("spent_today_ms", p.getLong("spent_today_ms", 0L) + elapsed).commit();
    }

    public static synchronized boolean isLimitReached(Context context) {
        SharedPreferences p = prefs(context);
        resetIfNewDay(p);
        int limit = p.getInt("daily_limit", 0);
        if (limit <= 0) return false;
        limit += p.getInt("bonus_minutes_today", 0);
        long elapsed = startedAt == 0L ? 0L : Math.max(0L, SystemClock.elapsedRealtime() - startedAt);
        return p.getLong("spent_today_ms", 0L) + elapsed >= limit * 60000L;
    }
}
