package com.btl.ltnc.server.command;

import com.btl.ltnc.common.Request;
import com.btl.ltnc.common.exception.AuthenticationException;
import com.btl.ltnc.domain.Bidder;
import com.btl.ltnc.server.ClientContext;
import com.btl.ltnc.service.AuctionService;
import java.io.Serializable;

/** Lenh PlaceBid. */
public class BidCommand implements Command<Request.PlaceBid> {
    private final AuctionService service;

    public BidCommand(AuctionService service) {
        this.service = service;
    }

    @Override
    public Serializable execute(Request.PlaceBid request, ClientContext client) throws Exception {
        if (!(client.user() instanceof Bidder bidder)) {
            throw new AuthenticationException("Chi tai khoan BIDDER moi duoc dat gia");
        }
        service.placeBid(request.auctionId(), bidder, request.amount());
        return null;
    }
}
