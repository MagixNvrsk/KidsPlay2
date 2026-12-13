package com.magix.kidsplay;

/** Clock-safe helpers for the short parent-PIN lockout. */
public final class PinLockout {
    public static final long LOCKOUT_MILLIS = 30000L;

    private PinLockout() { }

    /**
     * Uses both clocks while the same boot is active. If elapsedRealtime moved
     * backwards, the device rebooted and the persisted wall-clock deadline is
     * used instead of an obsolete monotonic deadline from the previous boot.
     */
    public static boolean isLocked(long wallDeadline, long elapsedStarted,
            long elapsedDeadline, long wallNow, long elapsedNow) {
        if (wallDeadline <= 0L) return false;
        if (elapsedStarted > 0L && elapsedNow >= elapsedStarted) {
            return wallNow < wallDeadline || elapsedNow < elapsedDeadline;
        }
        return wallNow < wallDeadline;
    }

    public static int nextFailureCount(int current) {
        return current < 0 ? 1 : (current == Integer.MAX_VALUE ? Integer.MAX_VALUE : current + 1);
    }
}
