package com.btl.ltnc.dao;

import com.btl.ltnc.domain.User;
import java.util.List;

/** Truy cap nguoi dung. */
public interface UserDao {
    void save(User user);

    User findByUsername(String username);

    User findById(String userId);

    List<User> findAll();
}
