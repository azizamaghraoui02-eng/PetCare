package com.example.petcare;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import com.example.petcare.util.PasswordHasher;

import org.junit.Test;

import java.util.Arrays;

/**
 * Unit tests for PasswordHasher (run without a device: ./gradlew testDebugUnitTest).
 */
public class PasswordHasherTest {

    private final char[] password = "Petcare123".toCharArray();
    private final char[] wrongPassword = "WrongPass123".toCharArray();

    @Test
    public void samePasswordAndSameSaltProducesSameHash() {
        byte[] salt = PasswordHasher.newSalt();

        byte[] first = PasswordHasher.hash(password, salt, PasswordHasher.ITERATIONS);
        byte[] second = PasswordHasher.hash(password, salt, PasswordHasher.ITERATIONS);

        assertTrue("Same input must give the same hash",
                Arrays.equals(first, second));
    }

    @Test
    public void samePasswordWithDifferentSaltProducesDifferentHash() {
        byte[] salt1 = PasswordHasher.newSalt();
        byte[] salt2 = PasswordHasher.newSalt();

        byte[] hash1 = PasswordHasher.hash(password, salt1, PasswordHasher.ITERATIONS);
        byte[] hash2 = PasswordHasher.hash(password, salt2, PasswordHasher.ITERATIONS);

        assertFalse("A different salt must change the hash", Arrays.equals(hash1, hash2));
        assertNotEquals("Each user must get a new random salt", salt1, salt2);
        assertFalse("The two salts must contain different bytes", Arrays.equals(salt1, salt2));
    }

    @Test
    public void wrongPasswordFailsVerification() {
        byte[] salt = PasswordHasher.newSalt();
        byte[] storedHash = PasswordHasher.hash(password, salt, PasswordHasher.ITERATIONS);

        assertTrue(PasswordHasher.verify(password, salt, PasswordHasher.ITERATIONS, storedHash));
        assertFalse(PasswordHasher.verify(wrongPassword, salt,
                PasswordHasher.ITERATIONS, storedHash));
    }
}
