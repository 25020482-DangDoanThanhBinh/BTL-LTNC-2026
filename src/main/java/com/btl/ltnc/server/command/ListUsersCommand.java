package com.btl.ltnc.server.command;

import com.btl.ltnc.common.Request;
import com.btl.ltnc.domain.User;
import com.btl.ltnc.server.ClientContext;
import com.btl.ltnc.server.DtoMapper;
import com.btl.ltnc.service.UserService;
import java.io.Serializable;
import java.util.ArrayList;

/** Lenh ListUsers. */
public class ListUsersCommand implements Command<Request.ListUsers> {
    private final UserService service;

    public ListUsersCommand(UserService service) {
        this.service = service;
    }

    @Override
    public Serializable execute(Request.ListUsers request, ClientContext client) throws Exception {
        ArrayList<Serializable> result = new ArrayList<>();
        for (User user : service.list(client.user())) {
            result.add(DtoMapper.toDto(user));
        }
        return result;
    }
}
