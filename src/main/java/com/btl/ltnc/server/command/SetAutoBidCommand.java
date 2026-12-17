package com.btl.ltnc.server.command;

import com.btl.ltnc.common.Request;
import com.btl.ltnc.common.exception.AuthenticationException;
import com.btl.ltnc.domain.Bidder;
import com.btl.ltnc.server.ClientContext;
import com.btl.ltnc.service.AuctionService;
import java.io.Serializable;

/** Lenh SetAutoBid. */
public class SetAutoBidCommand implements Command<Request.SetAutoBid> {
    private final AuctionService service;

    public SetAutoBidCommand(AuctionService service) {
        this.service = service;
    }

    @Override
    public Serializable execute(Request.SetAutoBid request, ClientContext client) throws Exception {
        if (!(client.user() instanceof Bidder bidder)) {
            throw new AuthenticationException("Chỉ người mua mới được bật đấu giá tự động");
        }
        service.setAutoBid(request.auctionId(), bidder, request.maxAmount());
        return null;
    }
}
