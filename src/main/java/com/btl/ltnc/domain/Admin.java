package com.btl.ltnc.domain;

/** Tai khoan Admin. */
public class Admin extends User {
    private static final long serialVersionUID = 1L;

    public Admin(String userId, String username, String password, String email) {
        super(userId, username, password, email);
    }

    @Override
    public String getRole() {
        return "ADMIN";
    }
}
