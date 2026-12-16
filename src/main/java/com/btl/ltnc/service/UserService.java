package com.btl.ltnc.service;

import com.btl.ltnc.common.exception.AuthenticationException;
import com.btl.ltnc.dao.UserDao;
import com.btl.ltnc.domain.Admin;
import com.btl.ltnc.domain.User;
import java.util.List;

/** Quan ly nguoi dung danh cho Admin. */
public class UserService {
    private final UserDao dao;

    public UserService(UserDao dao) {
        this.dao = dao;
    }

    public List<User> list(User actor) throws AuthenticationException {
        requireAdmin(actor);
        return dao.findAll();
    }

    public void setActive(User actor, String userId, boolean active) throws AuthenticationException {
        requireAdmin(actor);
        if (!active && actor.getUserId().equals(userId)) {
            throw new AuthenticationException("Không thể khóa chính tài khoản đang đăng nhập");
        }
        User target = dao.findById(userId);
        if (target == null || target instanceof Admin) {
            throw new AuthenticationException("Không thể khóa hoặc mở khóa tài khoản này");
        }
        target.setActive(active);
    }

    private void requireAdmin(User actor) throws AuthenticationException {
        if (!(actor instanceof Admin) || !actor.isActive()) {
            throw new AuthenticationException("Chỉ quản trị viên mới có quyền này");
        }
    }
}
