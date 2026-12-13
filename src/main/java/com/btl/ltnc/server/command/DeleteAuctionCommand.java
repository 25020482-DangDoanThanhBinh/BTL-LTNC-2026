package com.btl.ltnc.server.command;

import com.btl.ltnc.common.Request;
import com.btl.ltnc.server.ClientContext;
import com.btl.ltnc.service.AuctionService;
import java.io.Serializable;

/** Lenh DeleteAuction. */
public class DeleteAuctionCommand implements Command<Request.DeleteAuction> {
    private final AuctionService service;

    public DeleteAuctionCommand(AuctionService service) {
        this.service = service;
    }

    @Override
    public Serializable execute(Request.DeleteAuction request, ClientContext client) throws Exception {
        Permissions.requireManager(client.user(), service.require(request.auctionId()));
        service.deleteItem(request.auctionId(), request.expectedRevision());
        return null;
    }
}
