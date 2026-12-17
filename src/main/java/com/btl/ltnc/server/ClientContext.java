package com.btl.ltnc.server;

import com.btl.ltnc.common.exception.AuthenticationException;
import com.btl.ltnc.domain.User;

/** Danh tinh cua ket noi, do server quan ly. */
public interface ClientContext {
    void login(User user);

    User user() throws AuthenticationException;
}
