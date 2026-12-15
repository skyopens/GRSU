package com.grsu.grsu_graduation.dto;

/**
 * 密文信封，与前端store_service.ts里decryptStore的入参一一对应。
 * 字段名必须保持iv和data，前端按这两个字段直接解密。
 */
public class EncryptedPayload {
    private String iv;
    private String data;

    public EncryptedPayload() {}

    public EncryptedPayload(String iv, String data) {
        this.iv = iv;
        this.data = data;
    }

    public String getIv() {
        return iv;
    }

    public void setIv(String iv) {
        this.iv = iv;
    }

    public String getData() {
        return data;
    }

    public void setData(String data) {
        this.data = data;
    }
}