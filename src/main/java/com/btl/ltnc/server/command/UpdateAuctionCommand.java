package com.btl.ltnc.server.command;

import com.btl.ltnc.common.Request;
import com.btl.ltnc.server.ClientContext;
import com.btl.ltnc.service.AuctionService;
import java.io.Serializable;

/** Lenh UpdateAuction. */
public class UpdateAuctionCommand implements Command<Request.UpdateAuction> {
    private final AuctionService service;

    public UpdateAuctionCommand(AuctionService service) {
        this.service = service;
    }

    @Override
    public Serializable execute(Request.UpdateAuction request, ClientContext client) throws Exception {
        Permissions.requireManager(client.user(), service.require(request.auctionId()));
        service.updateItem(request.auctionId(), request.type(), request.spec(), request.increment(),
                request.expectedRevision());
        return null;
    }
}
