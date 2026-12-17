package com.btl.ltnc.common;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Map;

/** Thong tin phien gui cho client, khong chua doi tuong nguoi dung. */
public record AuctionDto(String id, String category, ItemSpec spec, String details, double shippingFee,
        double currentPrice, double increment, String leader, String sellerId, String sellerName,
        AuctionStatus status, LocalDateTime endTime, int revision) implements Serializable {

    public AuctionDto withBid(String bidder, double amount) {
        return new AuctionDto(id, category, spec, details, shippingFee, amount, increment, bidder,
                sellerId, sellerName, status, endTime, revision);
    }

    public double minNextBid() {
        return currentPrice + increment;
    }

    public Map<String, String> attrs() {
        return spec.attrs();
    }
}
