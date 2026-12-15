package com.grsu.grsu_graduation.service;

import org.springframework.stereotype.Component;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.HexFormat;

/** 密码哈希工具：每个密码用独立随机盐迭代210000次，存成pbkdf2-sha256$次数$盐$摘要。 */
@Component
public class PasswordHasher {
    public static final int ITERATIONS = 210_000;
    private static final int SALT_BYTES = 16;
    private static final int HASH_BITS = 256;

    private final SecureRandom random = new SecureRandom();

    /** 用新的随机盐计算明文密码的哈希。 */
    public String hash(String password) {
        byte[] salt = new byte[SALT_BYTES];
        random.nextBytes(salt);
        byte[] hash = pbkdf2(password, salt, ITERATIONS);
        return "pbkdf2-sha256$" + ITERATIONS + "$" + HexFormat.of().formatHex(salt) + "$" + HexFormat.of().formatHex(hash);
    }

    /** 校验明文密码与已存哈希是否匹配，格式不对或解析失败一律返回false。 */
    public boolean verify(String password, String stored) {
        boolean result = false;
        if (stored != null) {
            String[] parts = stored.split("\\$");
            if (parts.length == 4 && "pbkdf2-sha256".equals(parts[0])) {
                try {
                    int iterations = Integer.parseInt(parts[1]);
                    byte[] salt = HexFormat.of().parseHex(parts[2]);
                    byte[] expected = HexFormat.of().parseHex(parts[3]);
                    byte[] actual = pbkdf2(password, salt, iterations);
                    result = MessageDigest.isEqual(expected, actual);
                } catch (IllegalArgumentException ex) {
                    result = false;
                }
            }
        }
        return result;
    }

    private byte[] pbkdf2(String password, byte[] salt, int iterations) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, HASH_BITS);
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return factory.generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException ex) {
            throw new IllegalStateException("PBKDF2 password hashing failed", ex);
        }
    }
}
