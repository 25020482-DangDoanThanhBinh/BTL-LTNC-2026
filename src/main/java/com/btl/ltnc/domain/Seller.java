package com.btl.ltnc.domain;

/** Tai khoan Seller. */
public class Seller extends User {
    private static final long serialVersionUID = 1L;

    public Seller(String userId, String username, String password, String email) {
        super(userId, username, password, email);
    }

    @Override
    public String getRole() {
        return "SELLER";
    }
}
