package com.btl.ltnc.service;

import com.btl.ltnc.common.exception.AuthenticationException;
import com.btl.ltnc.dao.UserDao;
import com.btl.ltnc.domain.Bidder;
import com.btl.ltnc.domain.Seller;
import com.btl.ltnc.domain.User;
import java.util.regex.Pattern;

/** Dang nhap va dang ky. */
public class AuthService {
    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s.]+(\\.[^@\\s.]+)*\\.[^@\\s.]{2,}");
    private final UserDao dao;
    private int sequence = 100;

    public AuthService(UserDao dao) {
        this.dao = dao;
    }

    public User login(String username, String password) throws AuthenticationException {
        User user = username == null ? null : dao.findByUsername(username.trim());
        if (user == null || !user.passwordMatches(password)) {
            throw new AuthenticationException("Sai tên đăng nhập hoặc mật khẩu");
        }
        if (!user.isActive()) {
            throw new AuthenticationException("Tài khoản đã bị khóa");
        }
        return user;
    }

    public synchronized User register(String username, String password, String email, String role,
            double balance) throws AuthenticationException {
        if (username == null || username.isBlank()) {
            throw new AuthenticationException("Tên đăng nhập không được để trống");
        }
        if (password == null || password.length() < 4) {
            throw new AuthenticationException("Mật khẩu phải từ 4 ký tự trở lên");
        }
        if (email == null || !EMAIL.matcher(email.trim()).matches()) {
            throw new AuthenticationException("Email không hợp lệ");
        }
        if (dao.findByUsername(username.trim()) != null) {
            throw new AuthenticationException("Tên đăng nhập đã tồn tại");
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
            throw new AuthenticationException("Vai trò hoặc số dư không hợp lệ");
        }
        dao.save(user);
        return user;
    }
}
