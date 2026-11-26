package com.example.petcare.util;

import android.util.Base64;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Password hashing based on PBKDF2WithHmacSHA256 (part of the JDK/Android,
 * no external library and no proprietary service).
 *
 * Vocabulary used in the oral exam:
 * - HASH: a one-way fingerprint of data. Hashing a password cannot be reversed,
 *   which is why we store the hash and not the password (or an encryption of it).
 * - SALT: 16 random bytes generated for each user. It is stored next to the hash.
 *   It makes two identical passwords produce different hashes, so precomputed
 *   "rainbow tables" cannot be reused.
 * - ITERATIONS: the hash is computed 600000 times (OWASP recommendation). Each
 *   iteration makes brute-force attacks much slower for an attacker, while a
 *   normal login only costs a fraction of a second.
 */
public final class PasswordHasher {

    public static final int ITERATIONS = 600_000;
    public static final int KEY_LENGTH_BITS = 256;
    public static final int SALT_LENGTH_BYTES = 16;

    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHasher() {
    }

    /** Creates a new random salt (a new one for every registered user). */
    public static byte[] newSalt() {
        byte[] salt = new byte[SALT_LENGTH_BYTES];
        RANDOM.nextBytes(salt);
        return salt;
    }

    /** Computes the PBKDF2 hash. Pure Java, so it can be unit tested on the JVM. */
    public static byte[] hash(char[] password, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, KEY_LENGTH_BITS);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance(ALGORITHM);
            return factory.generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2 is not available on this device", e);
        } finally {
            spec.clearPassword();
        }
    }

    /**
     * Hashes the typed password with the stored salt and compares it to the
     * stored hash using MessageDigest.isEqual (constant-time comparison).
     * equals() would stop at the first different byte and leak timing information.
     */
    public static boolean verify(char[] password, byte[] salt, int iterations, byte[] expectedHash) {
        byte[] actualHash = hash(password, salt, iterations);
        try {
            return MessageDigest.isEqual(actualHash, expectedHash);
        } finally {
            Arrays.fill(actualHash, (byte) 0);
        }
    }

    /** Base64 is only an encoding (not encryption): it stores binary bytes as text in Room. */
    public static String encode(byte[] value) {
        return Base64.encodeToString(value, Base64.NO_WRAP);
    }

    public static byte[] decode(String value) {
        return Base64.decode(value, Base64.NO_WRAP);
    }
}
