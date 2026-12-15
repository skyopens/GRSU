package com.grsu.grsu_graduation.service;

import com.grsu.grsu_graduation.dto.EncryptedPayload;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * 商城数据的加解密和图片重命名，参数必须与client/tool/protect.cjs完全一致：
 *   密钥：sha256(storeKey)，32字节，直接作为AES-256原始密钥
 *   文本：AES-256-GCM，随机12字节IV，密文末尾附16字节认证标签，标准base64编码
 *   文件名：sha256hex(storeSalt+"store/"+原始相对路径)的前16个十六进制字符加原扩展名
 */
@Component
public class StoreCipher {
    private static final int IV_LEN = 12;
    private static final int TAG_BITS = 128;
    private static final String PICTURE_PREFIX = "store/";

    private final SecureRandom random = new SecureRandom();
    private final SecretKeySpec key;
    private final String salt;

    public StoreCipher(@Value("${store.key}") String storeKey, @Value("${store.salt}") String storeSalt) {
        this.key = new SecretKeySpec(sha256(storeKey), "AES");
        this.salt = storeSalt;
    }

    /**
     * 明文加密成{iv,data}信封，格式与protect.cjs生成的密文一致，前端decryptStore无需改动。
     */
    public EncryptedPayload encrypt(String plain) {
        byte[] iv = new byte[IV_LEN];
        random.nextBytes(iv);

        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            // doFinal已经把16字节GCM认证标签附在密文末尾，正好符合Web Crypto解密时的格式要求
            byte[] body = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            return new EncryptedPayload(base64(iv), base64(body));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("商城数据加密失败", ex);
        }
    }

    /**
     * 图片字节加密成[12字节IV][密文+16字节GCM标签]，与protect.cjs写出的二进制布局一致。
     * 上面的文本方法返回base64信封，上传图片需要单独走这个方法。
     */
    public byte[] encryptBytes(byte[] plain) {
        byte[] iv = new byte[IV_LEN];
        random.nextBytes(iv);

        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            byte[] body = cipher.doFinal(plain);
            byte[] result = new byte[iv.length + body.length];
            System.arraycopy(iv, 0, result, 0, iv.length);
            System.arraycopy(body, 0, result, iv.length, body.length);
            return result;
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("商城图片加密失败", ex);
        }
    }

    /**
     * 原始相对路径转公开文件名，规则与protect.cjs里的hashName一致：
     * 对salt+"store/"+相对路径取sha256，保留目录和扩展名，文件名取前16个十六进制字符。
     * 例如pet/skill/1.png变成pet/skill/ee6eded97ca6165b.png。
     */
    public String hashPicture(String relPath) {
        String hashed = hex(sha256(salt + PICTURE_PREFIX + relPath)).substring(0, 16);
        int slash = relPath.lastIndexOf('/');
        int dot = relPath.lastIndexOf('.');
        String dir = slash < 0 ? "" : relPath.substring(0, slash + 1);
        String ext = dot > slash ? relPath.substring(dot) : "";
        return dir + hashed + ext;
    }

    private static byte[] sha256(String text) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("找不到 SHA-256 算法", ex);
        }
    }

    private static String hex(byte[] bytes) {
        StringBuilder builder = new StringBuilder(bytes.length * 2);
        for (byte one : bytes) {
            builder.append(Character.forDigit((one >> 4) & 0xF, 16));
            builder.append(Character.forDigit(one & 0xF, 16));
        }
        return builder.toString();
    }

    private static String base64(byte[] bytes) {
        return Base64.getEncoder().encodeToString(bytes);
    }
}