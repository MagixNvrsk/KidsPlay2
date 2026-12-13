package com.magix.kidsplay;

/** Pure policy for starting the background screen-time tracker. */
public final class BackgroundTimePolicy {
    private BackgroundTimePolicy() {}

    public static boolean shouldTrack(boolean requested, boolean hasPlayer,
            boolean prepared, boolean playing) {
        return requested && hasPlayer && prepared && playing;
    }

    /** Only transient focus loss may be resumed automatically when focus returns. */
    public static boolean shouldResumeAfterFocusGain(boolean transientLoss, boolean wasPlaying) {
        return transientLoss && wasPlaying;
    }
}
