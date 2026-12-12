package com.btl.ltnc.domain;

import java.io.Serializable;

/** Nguoi dung. */
public abstract class User implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String userId;
    private final String username;
    private final String password;
    private final String email;
    private volatile boolean active = true;

    protected User(String userId, String username, String password, String email) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Ten dang nhap khong duoc de trong");
        }
        this.userId = userId;
        this.username = username;
        this.password = password;
        this.email = email;
    }

    public String getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public boolean passwordMatches(String candidate) {
        return password.equals(candidate);
    }

    public String getEmail() {
        return email;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public double getBalance() {
        return 0;
    }

    public abstract String getRole();
}
