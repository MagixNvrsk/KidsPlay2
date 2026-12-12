package com.magix.kidsplay;

import org.junit.Test;
import static org.junit.Assert.*;

public class ScreenTimeMathTest {
    @Test public void zeroOrNegativeDailyLimitMeansUnlimited() {
        assertFalse(ScreenTimeMath.isLimitReached(0, 60, Long.MAX_VALUE, 1000));
        assertFalse(ScreenTimeMath.isLimitReached(-1, 0, Long.MAX_VALUE, Long.MAX_VALUE));
        assertEquals(Long.MAX_VALUE, ScreenTimeMath.remainingMillis(0, 0, 0, 0));
    }

    @Test public void bonusTimeExtendsAllowance() {
        assertEquals(90L * 60000L, ScreenTimeMath.allowanceMillis(60, 30));
        assertFalse(ScreenTimeMath.isLimitReached(60, 30, 60L * 60000L, 1));
        assertTrue(ScreenTimeMath.isLimitReached(60, 30, 90L * 60000L, 0));
    }

    @Test public void boundaryIsInclusive() {
        assertFalse(ScreenTimeMath.isLimitReached(15, 0, 14L * 60000L, 59999L));
        assertTrue(ScreenTimeMath.isLimitReached(15, 0, 14L * 60000L, 60000L));
    }

    @Test public void arithmeticSaturatesInsteadOfOverflowing() {
        assertEquals(Long.MAX_VALUE, ScreenTimeMath.saturatedAdd(Long.MAX_VALUE - 2, 10));
        assertEquals(5L, ScreenTimeMath.saturatedAdd(-10, 5));
        assertEquals(2L * Integer.MAX_VALUE * 60000L,
            ScreenTimeMath.allowanceMillis(Integer.MAX_VALUE, Integer.MAX_VALUE));
    }

    @Test public void negativeElapsedAndBonusDoNotReduceUsedTimeOrAllowance() {
        assertEquals(60L * 60000L, ScreenTimeMath.allowanceMillis(60, -10));
        assertTrue(ScreenTimeMath.isLimitReached(1, 0, 60000L, -500L));
    }

    @Test public void remainingTimeAccountsForSpentAndCurrentSession() {
        assertEquals(1000L, ScreenTimeMath.remainingMillis(15, 0,
            14L * 60000L, 59000L));
        assertEquals(0L, ScreenTimeMath.remainingMillis(15, 0,
            15L * 60000L, 0L));
        assertEquals(30000L, ScreenTimeMath.remainingMillis(15, 1,
            15L * 60000L, 30000L));
    }

    @Test public void nextCheckMovesToNearDeadline() {
        assertEquals(1000L, ScreenTimeMath.nextCheckDelayMillis(Long.MAX_VALUE));
        assertEquals(250L, ScreenTimeMath.nextCheckDelayMillis(250L));
        assertEquals(1L, ScreenTimeMath.nextCheckDelayMillis(0L));
        assertEquals(1L, ScreenTimeMath.nextCheckDelayMillis(-5L));
    }
}
