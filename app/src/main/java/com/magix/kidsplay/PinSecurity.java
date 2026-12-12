package com.magix.kidsplay;

import java.security.MessageDigest;
import java.security.SecureRandom;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Salted PIN hashing compatible with the app's API 13 minimum. */
public final class PinSecurity {
    public static final String ALGORITHM = "pbkdf2_hmac_sha1";
    private static final int ITERATIONS = 85000;
    private static final int KEY_BITS = 256;
    private static final int SALT_BYTES = 24;
    private PinSecurity() { }

    public static byte[] newSalt() {
        byte[] salt = new byte[SALT_BYTES];
        new SecureRandom().nextBytes(salt);
        return salt;
    }

    public static String hashPin(String pin, byte[] salt) {
        if (pin == null || salt == null || salt.length < 16) return "";
        PBEKeySpec spec = new PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_BITS);
        try {
            byte[] result = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1")
                .generateSecret(spec).getEncoded();
            return toHex(result);
        } catch (Exception error) {
            throw new IllegalStateException("PIN hashing is unavailable", error);
        } finally { spec.clearPassword(); }
    }

    public static boolean verify(String pin, byte[] salt, String storedHash, boolean modern) {
        if (pin == null || salt == null || salt.length < 16 || storedHash == null) return false;
        try {
            byte[] expected = fromHex(storedHash);
            byte[] actual;
            if (modern) actual = fromHex(hashPin(pin, salt));
            else {
                MessageDigest digest = MessageDigest.getInstance("SHA-256");
                digest.update(salt);
                actual = digest.digest(pin.getBytes("UTF-8"));
            }
            return expected.length > 0 && MessageDigest.isEqual(expected, actual);
        } catch (Exception error) { return false; }
    }

    private static String toHex(byte[] value) {
        StringBuilder out = new StringBuilder(value.length * 2);
        for (byte b : value) out.append(String.format(java.util.Locale.US, "%02x", b & 255));
        return out.toString();
    }

    private static byte[] fromHex(String value) {
        if (value == null || value.length() == 0 || (value.length() & 1) != 0) return new byte[0];
        byte[] out = new byte[value.length() / 2];
        try {
            for (int i = 0; i < out.length; i++) out[i] = (byte) Integer.parseInt(value.substring(i * 2, i * 2 + 2), 16);
            return out;
        } catch (RuntimeException error) { return new byte[0]; }
    }
}