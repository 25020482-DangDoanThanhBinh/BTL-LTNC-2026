package com.btl.ltnc.domain;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;

/** Nguoi dung. */
public abstract class User implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String userId;
    private final String username;
    /** Chi luu ban bam, khong luu mat khau goc. */
    private String password;
    private final String email;
    private volatile boolean active = true;

    protected User(String userId, String username, String password, String email) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Tên đăng nhập không được để trống");
        }
        this.userId = userId;
        this.username = username;
        this.password = Passwords.hash(password);
        this.email = email;
    }

    public String getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public boolean passwordMatches(String candidate) {
        return Passwords.matches(candidate, password);
    }

    /** File du lieu cu con mat khau dang chu thuong: bam ngay khi doc len. */
    private void readObject(ObjectInputStream in) throws IOException, ClassNotFoundException {
        in.defaultReadObject();
        if (!Passwords.isHashed(password)) {
            password = Passwords.hash(password);
        }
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
