package com.digitalequb.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

public final class PasswordHasher {

    private static final String ALGORITHM = "SHA-256";
    private static final int SALT_BYTES = 16;

    private PasswordHasher() {}

    public static String generateSalt() {
        byte[] salt = new byte[SALT_BYTES];
        new SecureRandom().nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    public static String hash(String plainPassword, String saltBase64) {
        try {
            MessageDigest digest = MessageDigest.getInstance(ALGORITHM);
            byte[] salt = Base64.getDecoder().decode(saltBase64);
            digest.update(salt);
            byte[] hash = digest.digest(plainPassword.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(ALGORITHM + " not available", e);
        }
    }

    public static boolean verify(String plainPassword, String saltBase64, String expectedHash) {
        return hash(plainPassword, saltBase64).equals(expectedHash);
    }
}