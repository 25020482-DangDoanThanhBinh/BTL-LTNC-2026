package com.btl.ltnc.server.command;

import com.btl.ltnc.common.Request;
import com.btl.ltnc.domain.Auction;
import com.btl.ltnc.server.ClientContext;
import com.btl.ltnc.server.DtoMapper;
import com.btl.ltnc.service.AuctionService;
import java.io.Serializable;
import java.util.ArrayList;

/** Lenh ListAuctions. */
public class ListAuctionsCommand implements Command<Request.ListAuctions> {
    private final AuctionService service;

    public ListAuctionsCommand(AuctionService service) {
        this.service = service;
    }

    @Override
    public Serializable execute(Request.ListAuctions request, ClientContext client) throws Exception {
        client.user();
        ArrayList<Serializable> result = new ArrayList<>();
        for (Auction auction : service.getAllAuctions()) {
            result.add(DtoMapper.toDto(auction));
        }
        return result;
    }
}
