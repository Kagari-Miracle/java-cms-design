package com.example.cms.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

/**
 * 口令工具：SHA-256(salt + 明文)，盐值 16 位十六进制。
 * 数据库字段 password 为 64 位小写十六进制，salt 为 16 位。
 */
public final class PasswordUtil {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final char[] HEX = "0123456789abcdef".toCharArray();

    private PasswordUtil() {
    }

    /** 生成 16 位十六进制盐值。 */
    public static String generateSalt() {
        byte[] bytes = new byte[8];
        RANDOM.nextBytes(bytes);
        return toHex(bytes);
    }

    /** SHA-256(salt + rawPassword)。 */
    public static String hash(String salt, String rawPassword) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] value = digest.digest((salt + rawPassword).getBytes(StandardCharsets.UTF_8));
            return toHex(value);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("当前 JDK 不支持 SHA-256", e);
        }
    }

    /** 校验明文与库中摘要是否一致。 */
    public static boolean matches(String salt, String rawPassword, String storedHash) {
        if (salt == null || storedHash == null || rawPassword == null) {
            return false;
        }
        return hash(salt, rawPassword).equalsIgnoreCase(storedHash);
    }

    private static String toHex(byte[] bytes) {
        char[] chars = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            int b = bytes[i] & 0xFF;
            chars[i * 2] = HEX[b >>> 4];
            chars[i * 2 + 1] = HEX[b & 0x0F];
        }
        return new String(chars);
    }
}
