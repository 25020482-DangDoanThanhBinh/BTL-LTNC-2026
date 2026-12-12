package com.btl.ltnc.dao;

import com.btl.ltnc.domain.Auction;
import java.util.List;

/** Truy cap phien dau gia. */
public interface AuctionDao {
    void save(Auction auction);

    Auction findById(String auctionId);

    List<Auction> findAll();

    void delete(String auctionId);
}
