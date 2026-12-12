package com.btl.ltnc.service;

import com.btl.ltnc.common.exception.AuthenticationException;
import com.btl.ltnc.dao.UserDao;
import com.btl.ltnc.domain.Bidder;
import com.btl.ltnc.domain.Seller;
import com.btl.ltnc.domain.User;

/** Dang nhap va dang ky. */
public class AuthService {
    private final UserDao dao;
    private int sequence = 100;

    public AuthService(UserDao dao) {
        this.dao = dao;
    }

    public User login(String username, String password) throws AuthenticationException {
        User user = username == null ? null : dao.findByUsername(username.trim());
        if (user == null || !user.passwordMatches(password)) {
            throw new AuthenticationException("Sai ten dang nhap hoac mat khau");
        }
        if (!user.isActive()) {
            throw new AuthenticationException("Tai khoan da bi khoa");
        }
        return user;
    }

    public synchronized User register(String username, String password, String email, String role,
            double balance) throws AuthenticationException {
        if (username == null || username.isBlank()) {
            throw new AuthenticationException("Ten dang nhap khong duoc de trong");
        }
        if (password == null || password.length() < 4) {
            throw new AuthenticationException("Mat khau phai tu 4 ky tu tro len");
        }
        if (email == null || !email.contains("@")) {
            throw new AuthenticationException("Email khong hop le");
        }
        if (dao.findByUsername(username.trim()) != null) {
            throw new AuthenticationException("Ten dang nhap da ton tai");
        }
        do {
            sequence++;
        } while (dao.findById("U" + sequence) != null);
        String id = "U" + sequence;
        User user;
        if ("SELLER".equalsIgnoreCase(role)) {
            user = new Seller(id, username.trim(), password, email.trim());
        } else if ("BIDDER".equalsIgnoreCase(role) && balance >= 0 && Double.isFinite(balance)) {
            user = new Bidder(id, username.trim(), password, email.trim(), balance);
        } else {
            throw new AuthenticationException("Vai tro hoac so du khong hop le");
        }
        dao.save(user);
        return user;
    }
}
