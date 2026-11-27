package com.example.cms.util;

import org.junit.jupiter.api.Test;

import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordUtilTest {

    @Test
    void saltShouldBe16HexChars() {
        String salt = PasswordUtil.generateSalt();
        assertEquals(16, salt.length());
        assertTrue(salt.matches("[0-9a-f]{16}"));
    }

    @Test
    void hashShouldBe64HexCharsAndDeterministic() {
        String salt = "0011223344556677";
        String hash = PasswordUtil.hash(salt, "Admin@2026");
        assertEquals(64, hash.length());
        assertTrue(hash.matches("[0-9a-f]{64}"));
        assertEquals(hash, PasswordUtil.hash(salt, "Admin@2026"));
    }

    @Test
    void hashShouldMatchSha256OfSaltAndPassword() throws Exception {
        String salt = "a1b2c3d4e5f60718";
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] bytes = digest.digest((salt + "Admin@2026").getBytes(StandardCharsets.UTF_8));
        StringBuilder expected = new StringBuilder();
        for (byte b : bytes) {
            expected.append(String.format("%02x", b));
        }
        assertEquals(expected.toString(), PasswordUtil.hash(salt, "Admin@2026"));
    }

    @Test
    void matchesShouldRejectWrongPassword() {
        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hash(salt, "Editor@2026");
        assertTrue(PasswordUtil.matches(salt, "Editor@2026", hash));
        assertFalse(PasswordUtil.matches(salt, "Editor@2027", hash));
    }

    @Test
    void differentSaltShouldProduceDifferentHash() {
        assertNotEquals(PasswordUtil.hash("0011223344556677", "same"),
                PasswordUtil.hash("8899aabbccddeeff", "same"));
    }
}
