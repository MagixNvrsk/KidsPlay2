package com.magix.kidsplay;

/** Pure arithmetic for daily screen-time limits; kept separate for JVM unit tests. */
public final class ScreenTimeMath {
    private static final long MILLIS_PER_MINUTE = 60000L;

    private ScreenTimeMath() {}

    public static long allowanceMillis(int dailyLimitMinutes, int bonusMinutes) {
        if (dailyLimitMinutes <= 0) return Long.MAX_VALUE;
        long minutes = (long) dailyLimitMinutes + Math.max(0, bonusMinutes);
        if (minutes > Long.MAX_VALUE / MILLIS_PER_MINUTE) return Long.MAX_VALUE;
        return minutes * MILLIS_PER_MINUTE;
    }

    public static long saturatedAdd(long first, long second) {
        if (first < 0L) first = 0L;
        if (second < 0L) second = 0L;
        if (Long.MAX_VALUE - first < second) return Long.MAX_VALUE;
        return first + second;
    }

    public static boolean isLimitReached(int dailyLimitMinutes, int bonusMinutes,
                                         long spentMillis, long elapsedMillis) {
        if (dailyLimitMinutes <= 0) return false;
        long used = saturatedAdd(spentMillis, elapsedMillis);
        return used >= allowanceMillis(dailyLimitMinutes, bonusMinutes);
    }
}
