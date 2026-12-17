package com.btl.ltnc.server.command;

import com.btl.ltnc.common.Request;
import com.btl.ltnc.common.exception.AuthenticationException;
import com.btl.ltnc.domain.Seller;
import com.btl.ltnc.server.ClientContext;
import com.btl.ltnc.service.AuctionService;
import java.io.Serializable;
import java.time.LocalDateTime;

/** Lenh CreateAuction. */
public class CreateAuctionCommand implements Command<Request.CreateAuction> {
    private final AuctionService service;

    public CreateAuctionCommand(AuctionService service) {
        this.service = service;
    }

    @Override
    public Serializable execute(Request.CreateAuction request, ClientContext client) throws Exception {
        if (!(client.user() instanceof Seller seller)) {
            throw new AuthenticationException("Chỉ người bán mới được tạo phiên");
        }
        if (request.hours() <= 0 || request.hours() > 24 * 365) {
            throw new IllegalArgumentException("Thời lượng không hợp lệ");
        }
        return service.createAuction(seller, request.type(), request.spec(), request.increment(),
                LocalDateTime.now().plusHours(request.hours())).getAuctionId();
    }
}
