package com.btl.ltnc.dao;

import com.btl.ltnc.domain.User;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Luu nguoi dung trong bo nho. */
public class InMemoryUserDao implements UserDao {
    private final Map<String, User> users = new LinkedHashMap<>();

    @Override
    public synchronized void save(User user) {
        users.put(user.getUserId(), user);
    }

    @Override
    public synchronized User findByUsername(String username) {
        return users.values().stream()
                .filter(u -> u.getUsername().equalsIgnoreCase(username))
                .findFirst()
                .orElse(null);
    }

    @Override
    public synchronized User findById(String userId) {
        return users.get(userId);
    }

    @Override
    public synchronized List<User> findAll() {
        return new ArrayList<>(users.values());
    }
}
