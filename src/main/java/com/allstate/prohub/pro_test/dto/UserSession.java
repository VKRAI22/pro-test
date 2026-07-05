package com.allstate.prohub.pro_test.dto;

import java.io.Serializable;

public class UserSession implements Serializable {
    private String username;
    private String clearTextPassword;

    public UserSession() {}
    public UserSession(String username, String clearTextPassword) {
        this.username = username;
        this.clearTextPassword = clearTextPassword;
    }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getClearTextPassword() { return clearTextPassword; }
    public void setClearTextPassword(String clearTextPassword) { this.clearTextPassword = clearTextPassword; }
}