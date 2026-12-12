package com.magix.kidsplay;

import java.util.HashSet;
import java.util.Set;

/** Prevents recursive media scans from following directory cycles or unbounded trees. */
public final class ScanGuard {
    public static final int MAX_DEPTH = 32;
    private final Set<String> visitedDirectories = new HashSet<String>();

    private ScanGuard() {}

    public static boolean isDepthAllowed(int depth) {
        return depth >= 0 && depth <= MAX_DEPTH;
    }

    /** Returns false when this directory identity has already been visited. */
    public boolean markDirectoryVisited(String identity) {
        return identity != null && identity.length() > 0 && visitedDirectories.add(identity);
    }
}
