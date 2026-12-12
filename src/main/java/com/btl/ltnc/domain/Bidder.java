package com.btl.ltnc.domain;

/** Nguoi mua. */
public class Bidder extends User {
    private static final long serialVersionUID = 1L;
    private final double balance;

    public Bidder(String userId, String username, String password, String email, double balance) {
        super(userId, username, password, email);
        if (!(balance >= 0)) {
            throw new IllegalArgumentException("So du ban dau khong duoc am");
        }
        this.balance = balance;
    }

    @Override
    public double getBalance() {
        return balance;
    }

    @Override
    public String getRole() {
        return "BIDDER";
    }
}
