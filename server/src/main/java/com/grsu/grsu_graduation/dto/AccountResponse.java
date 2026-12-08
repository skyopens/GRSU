package com.grsu.grsu_graduation.dto;

// Public account fields returned to the current administrator.
public class AccountResponse {
    private String username;

    private String displayName;

    public AccountResponse() {
    }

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