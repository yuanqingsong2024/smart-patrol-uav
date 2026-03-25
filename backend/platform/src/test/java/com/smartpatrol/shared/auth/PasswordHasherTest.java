package com.smartpatrol.shared.auth;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PasswordHasherTest {
    private final PasswordHasher passwordHasher = new PasswordHasher();

    @Test
    void hashAndMatchShouldWork() {
        String hashed = passwordHasher.hash("demo-pass");

        assertTrue(passwordHasher.isHashed(hashed));
        assertTrue(passwordHasher.matches("demo-pass", hashed));
        assertFalse(passwordHasher.matches("wrong-pass", hashed));
    }

    @Test
    void isHashedShouldRejectPlaintext() {
        assertFalse(passwordHasher.isHashed("plain-text"));
    }
}
