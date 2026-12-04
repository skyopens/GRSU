package com.grsu.grsu_graduation.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * POST /apis/auth/login 的请求体，只承载登录所需的用户名和密码。
 */
public class LoginRequest {
    @NotBlank
    private String username;

    @NotBlank
    private String password;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
