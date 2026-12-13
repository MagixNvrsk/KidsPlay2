package com.magix.kidsplay;

import org.junit.Test;
import static org.junit.Assert.*;

public class PinLockoutTest {
    @Test public void locksWhileBothDeadlinesRemain() {
        assertTrue(PinLockout.isLocked(40000L, 10000L, 40000L, 20000L, 20000L));
    }

    @Test public void wallClockRollbackCannotShortenSameBootLockout() {
        assertTrue(PinLockout.isLocked(40000L, 10000L, 40000L, 5000L, 20000L));
    }

    @Test public void wallClockForwardCannotShortenSameBootLockout() {
        assertTrue(PinLockout.isLocked(40000L, 10000L, 40000L, 90000L, 20000L));
    }

    @Test public void rebootFallsBackToWallDeadline() {
        assertTrue(PinLockout.isLocked(40000L, 10000L, 40000L, 20000L, 100L));
        assertFalse(PinLockout.isLocked(40000L, 10000L, 40000L, 50000L, 100L));
    }

    @Test public void expiredOrMissingDeadlineIsNotLocked() {
        assertFalse(PinLockout.isLocked(0L, 0L, 0L, 100L, 100L));
        assertFalse(PinLockout.isLocked(100L, 10L, 100L, 100L, 100L));
    }

    @Test public void failureCounterDoesNotOverflow() {
        assertEquals(1, PinLockout.nextFailureCount(0));
        assertEquals(1, PinLockout.nextFailureCount(-1));
        assertEquals(Integer.MAX_VALUE, PinLockout.nextFailureCount(Integer.MAX_VALUE));
    }
}
