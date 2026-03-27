package com.smartpatrol.shared.auth;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import org.springframework.stereotype.Component;

@Component
public class PasswordHasher {
    private static final String PREFIX = "pbkdf2";
    private static final int ITERATIONS = 120000;
    private static final int SALT_BYTES = 16;
    private static final int KEY_LENGTH = 256;
    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";

    private final SecureRandom secureRandom = new SecureRandom();

    public String hash(String rawPassword) {
        byte[] salt = new byte[SALT_BYTES];
        secureRandom.nextBytes(salt);
        byte[] digest = derive(rawPassword, salt, ITERATIONS);
        return String.join(
            "$",
            PREFIX,
            String.valueOf(ITERATIONS),
            Base64.getEncoder().encodeToString(salt),
            Base64.getEncoder().encodeToString(digest)
        );
    }

    public boolean matches(String rawPassword, String storedPassword) {
        ParsedHash parsed = parse(storedPassword);
        if (parsed == null) {
            return false;
        }
        byte[] actual = derive(rawPassword, parsed.salt(), parsed.iterations());
        return java.security.MessageDigest.isEqual(actual, parsed.digest());
    }

    public boolean isHashed(String value) {
        return parse(value) != null;
    }

    private byte[] derive(String rawPassword, byte[] salt, int iterations) {
        try {
            PBEKeySpec spec = new PBEKeySpec(
                rawPassword == null ? new char[0] : rawPassword.toCharArray(),
                salt,
                iterations,
                KEY_LENGTH
            );
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("密码哈希计算失败", ex);
        }
    }

    private ParsedHash parse(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String[] parts = value.trim().split("\\$");
        if (parts.length != 4 || !PREFIX.equals(parts[0])) {
            return null;
        }
        try {
            int iterations = Integer.parseInt(parts[1]);
            byte[] salt = Base64.getDecoder().decode(parts[2].getBytes(StandardCharsets.UTF_8));
            byte[] digest = Base64.getDecoder().decode(parts[3].getBytes(StandardCharsets.UTF_8));
            if (iterations <= 0 || salt.length == 0 || digest.length == 0) {
                return null;
            }
            return new ParsedHash(iterations, salt, digest);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private record ParsedHash(int iterations, byte[] salt, byte[] digest) {}
}
