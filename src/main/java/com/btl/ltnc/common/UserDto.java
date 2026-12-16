package com.btl.ltnc.common;

import java.io.Serializable;

/** Thong tin nguoi dung gui cho client, khong co mat khau. */
public record UserDto(String id, String username, String role, boolean active, double balance,
        String email) implements Serializable {
}
