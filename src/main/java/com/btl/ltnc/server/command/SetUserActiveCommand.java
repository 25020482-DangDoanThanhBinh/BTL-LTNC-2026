package com.btl.ltnc.server.command;

import com.btl.ltnc.common.Request;
import com.btl.ltnc.server.ClientContext;
import com.btl.ltnc.service.UserService;
import java.io.Serializable;

/** Lenh SetUserActive. */
public class SetUserActiveCommand implements Command<Request.SetUserActive> {
    private final UserService service;

    public SetUserActiveCommand(UserService service) {
        this.service = service;
    }

    @Override
    public Serializable execute(Request.SetUserActive request, ClientContext client) throws Exception {
        service.setActive(client.user(), request.userId(), request.active());
        return null;
    }
}
