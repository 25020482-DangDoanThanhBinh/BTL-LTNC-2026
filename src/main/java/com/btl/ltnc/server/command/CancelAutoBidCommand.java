package com.btl.ltnc.server.command;

import com.btl.ltnc.common.Request;
import com.btl.ltnc.common.exception.AuthenticationException;
import com.btl.ltnc.domain.Bidder;
import com.btl.ltnc.server.ClientContext;
import com.btl.ltnc.service.AuctionService;
import java.io.Serializable;

/** Lenh CancelAutoBid. */
public class CancelAutoBidCommand implements Command<Request.CancelAutoBid> {
    private final AuctionService service;

    public CancelAutoBidCommand(AuctionService service) {
        this.service = service;
    }

    @Override
    public Serializable execute(Request.CancelAutoBid request, ClientContext client) throws Exception {
        if (!(client.user() instanceof Bidder bidder)) {
            throw new AuthenticationException("Chỉ người mua mới được tắt đấu giá tự động");
        }
        service.cancelAutoBid(request.auctionId(), bidder);
        return null;
    }
}
