package com.magix.kidsplay;

import org.junit.Test;
import static org.junit.Assert.*;

public class BackgroundTimePolicyTest {
    @Test public void doesNotTrackUntilBackgroundWasRequested() {
        assertFalse(BackgroundTimePolicy.shouldTrack(false, true, true, true));
    }

    @Test public void waitsForPlayerCreation() {
        assertFalse(BackgroundTimePolicy.shouldTrack(true, false, false, false));
    }

    @Test public void waitsForPreparation() {
        assertFalse(BackgroundTimePolicy.shouldTrack(true, true, false, false));
    }

    @Test public void doesNotChargeWhileUserPausedPlayback() {
        assertFalse(BackgroundTimePolicy.shouldTrack(true, true, true, false));
    }

    @Test public void doesNotChargeWhileAudioFocusHasPausedPlayback() {
        assertFalse(BackgroundTimePolicy.shouldTrack(true, true, true, false));
    }

    @Test public void tracksPreparedBackgroundPlayback() {
        assertTrue(BackgroundTimePolicy.shouldTrack(true, true, true, true));
    }
}
