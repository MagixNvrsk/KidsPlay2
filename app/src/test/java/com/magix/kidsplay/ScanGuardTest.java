package com.magix.kidsplay;

import org.junit.Test;
import static org.junit.Assert.*;

public class ScanGuardTest {
    @Test public void acceptsDepthThroughLimitAndRejectsDeeperValues() {
        assertTrue(ScanGuard.isDepthAllowed(0));
        assertTrue(ScanGuard.isDepthAllowed(ScanGuard.MAX_DEPTH));
        assertFalse(ScanGuard.isDepthAllowed(ScanGuard.MAX_DEPTH + 1));
        assertFalse(ScanGuard.isDepthAllowed(-1));
    }

    @Test public void directoryIdentityCanOnlyBeVisitedOnce() {
        ScanGuard guard = new ScanGuard();
        assertTrue(guard.markDirectoryVisited("file:/media"));
        assertFalse(guard.markDirectoryVisited("file:/media"));
        assertTrue(guard.markDirectoryVisited("file:/media/subfolder"));
    }

    @Test public void rejectsEmptyDirectoryIdentity() {
        ScanGuard guard = new ScanGuard();
        assertFalse(guard.markDirectoryVisited(null));
        assertFalse(guard.markDirectoryVisited(""));
    }
}
