package com.magix.kidsplay;

import org.junit.Test;
import static org.junit.Assert.*;

public class PinSecurityTest {
    @Test public void modernHashVerifiesOnlyMatchingPinAndSalt() {
        byte[] salt = new byte[24];
        for (int i = 0; i < salt.length; i++) salt[i] = (byte) (i + 1);
        String hash = PinSecurity.hashPin("1234", salt);
        assertTrue(PinSecurity.verify("1234", salt, hash, true));
        assertFalse(PinSecurity.verify("4321", salt, hash, true));
        byte[] otherSalt = salt.clone(); otherSalt[0]++;
        assertFalse(PinSecurity.verify("1234", otherSalt, hash, true));
    }

    @Test public void legacySha256HashCanBeVerifiedForMigration() throws Exception {
        byte[] salt = new byte[16];
        java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
        digest.update(salt);
        byte[] hash = digest.digest("2468".getBytes("UTF-8"));
        StringBuilder hex = new StringBuilder();
        for (byte b : hash) hex.append(String.format(java.util.Locale.US, "%02x", b & 255));
        assertTrue(PinSecurity.verify("2468", salt, hex.toString(), false));
        assertFalse(PinSecurity.verify("0000", salt, hex.toString(), false));
    }

    @Test public void malformedStoredHashesFailClosed() {
        assertFalse(PinSecurity.verify("1234", new byte[24], "xyz", true));
        assertFalse(PinSecurity.verify("1234", new byte[8], "00", true));
    }
}