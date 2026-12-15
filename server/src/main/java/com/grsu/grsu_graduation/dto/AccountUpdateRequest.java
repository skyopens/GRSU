package com.grsu.grsu_graduation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// 一次请求同时提交昵称和密码修改。
public class AccountUpdateRequest {
    @NotBlank
    @Size(max = 64)
    private String displayName;

    // 密码留空表示只改昵称，不校验也不更新密码。
    private String currentPassword;

    private String password;

    private String passwordAgain;

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getCurrentPassword() {
        return currentPassword;
    }

    public void setCurrentPassword(String currentPassword) {
        this.currentPassword = currentPassword;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getPasswordAgain() {
        return passwordAgain;
    }

    public void setPasswordAgain(String passwordAgain) {
        this.passwordAgain = passwordAgain;
    }
}