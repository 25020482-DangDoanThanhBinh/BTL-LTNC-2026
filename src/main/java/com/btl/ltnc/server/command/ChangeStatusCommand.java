package com.btl.ltnc.server.command;

import com.btl.ltnc.common.Request;
import com.btl.ltnc.server.ClientContext;
import com.btl.ltnc.service.AuctionService;
import java.io.Serializable;

/** Lenh ChangeStatus. */
public class ChangeStatusCommand implements Command<Request.ChangeStatus> {
    private final AuctionService service;

    public ChangeStatusCommand(AuctionService service) {
        this.service = service;
    }

    @Override
    public Serializable execute(Request.ChangeStatus request, ClientContext client) throws Exception {
        Permissions.requireManager(client.user(), service.require(request.auctionId()));
        service.changeStatus(request.auctionId(), request.expectedStatus(), request.target());
        return null;
    }
}
