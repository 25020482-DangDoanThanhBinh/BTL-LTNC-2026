package com.btl.ltnc.server.command;

import com.btl.ltnc.common.Request;
import com.btl.ltnc.server.ClientContext;
import com.btl.ltnc.server.DtoMapper;
import com.btl.ltnc.service.AuthService;
import java.io.Serializable;

/** Lenh Register. */
public class RegisterCommand implements Command<Request.Register> {
    private final AuthService service;

    public RegisterCommand(AuthService service) {
        this.service = service;
    }

    @Override
    public Serializable execute(Request.Register request, ClientContext client) throws Exception {
        return DtoMapper.toDto(service.register(request.username(), request.password(), request.email(),
                request.role(), request.balance()));
    }
}
