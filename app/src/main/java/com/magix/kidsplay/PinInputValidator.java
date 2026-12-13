package com.magix.kidsplay;

/** Validation shared by first-time PIN setup and PIN changes. */
public final class PinInputValidator {
    private PinInputValidator() { }

    public static boolean isValidPair(String first, String confirmation) {
        if (first == null || confirmation == null || first.length() != 4
                || !first.equals(confirmation)) return false;
        for (int i = 0; i < first.length(); i++) {
            char digit = first.charAt(i);
            if (digit < '0' || digit > '9') return false;
        }
        return true;
    }
}
