package com.btl.ltnc.service;

import com.btl.ltnc.domain.Auction;

/** Observer: nhan thong bao tu AuctionService. */
public interface AuctionObserver {
    void onNewBid(String auctionId, String bidderName, double amount);

    void onAuctionChanged(Auction auction);

    void onAuctionDeleted(String auctionId);
}
