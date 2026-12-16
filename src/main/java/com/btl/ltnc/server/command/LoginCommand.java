package com.btl.ltnc.server.command;

import com.btl.ltnc.common.Request;
import com.btl.ltnc.domain.User;
import com.btl.ltnc.server.ClientContext;
import com.btl.ltnc.server.DtoMapper;
import com.btl.ltnc.service.AuthService;
import java.io.Serializable;

/** Lenh Login. */
public class LoginCommand implements Command<Request.Login> {
    private final AuthService service;

    public LoginCommand(AuthService service) {
        this.service = service;
    }

    @Override
    public Serializable execute(Request.Login request, ClientContext client) throws Exception {
        User user = service.login(request.username(), request.password());
        client.login(user);
        return DtoMapper.toDto(user);
    }
}
