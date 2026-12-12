package com.btl.ltnc.dao;

import com.btl.ltnc.domain.Auction;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Luu phien trong bo nho. */
public class InMemoryAuctionDao implements AuctionDao {
    private final Map<String, Auction> auctions = new LinkedHashMap<>();

    @Override
    public synchronized void save(Auction auction) {
        auctions.put(auction.getAuctionId(), auction);
    }

    @Override
    public synchronized Auction findById(String auctionId) {
        return auctions.get(auctionId);
    }

    @Override
    public synchronized List<Auction> findAll() {
        return new ArrayList<>(auctions.values());
    }

    @Override
    public synchronized void delete(String auctionId) {
        auctions.remove(auctionId);
    }
}
