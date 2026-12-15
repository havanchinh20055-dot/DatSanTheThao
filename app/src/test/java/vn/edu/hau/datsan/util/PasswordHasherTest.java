package vn.edu.hau.datsan.util;

import static org.junit.Assert.*;

import org.junit.Test;

public class PasswordHasherTest {

    @Test
    public void verifyAcceptsOnlyTheSamePassword() {
        String salt = PasswordHasher.newSalt();
        String hash = PasswordHasher.hash("123456", salt);
        assertTrue(PasswordHasher.verify("123456", salt, hash));
        assertFalse(PasswordHasher.verify("1234567", salt, hash));
    }

    @Test
    public void differentSaltsGiveDifferentHashes() {
        assertNotEquals(PasswordHasher.hash("123456", PasswordHasher.newSalt()),
                PasswordHasher.hash("123456", PasswordHasher.newSalt()));
    }

    @Test
    public void hashIsNotThePlainPassword() {
        String salt = PasswordHasher.newSalt();
        assertFalse(PasswordHasher.hash("123456", salt).contains("123456"));
        assertEquals(64, PasswordHasher.hash("123456", salt).length());
    }
}
