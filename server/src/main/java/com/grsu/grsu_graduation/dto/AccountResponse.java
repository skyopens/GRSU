package com.grsu.grsu_graduation.dto;

// 当前登录账号的公开资料，只含用户名和昵称。
public class AccountResponse {
    private String username;

    private String displayName;

    public AccountResponse() {}

    public AccountResponse(String username, String displayName) {
        this.username = username;
        this.displayName = displayName;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }
}