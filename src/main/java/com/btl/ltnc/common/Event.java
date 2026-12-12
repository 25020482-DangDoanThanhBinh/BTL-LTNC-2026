package com.btl.ltnc.common;

import java.io.Serializable;

/** Thong bao realtime server day xuong. */
public sealed interface Event extends Serializable {
    /** Co gia moi. */
    record BidPlaced(String auctionId, String bidder, double amount) implements Event {
    }

    /** Phien duoc tao, sua hoac doi trang thai. */
    record AuctionChanged(AuctionDto auction) implements Event {
    }

    /** Phien bi xoa. */
    record AuctionDeleted(String auctionId) implements Event {
    }
}
