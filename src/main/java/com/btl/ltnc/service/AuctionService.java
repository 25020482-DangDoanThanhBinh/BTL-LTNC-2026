package com.btl.ltnc.service;

import com.btl.ltnc.common.AuctionStatus;
import com.btl.ltnc.common.ItemSpec;
import com.btl.ltnc.common.exception.AuctionClosedException;
import com.btl.ltnc.common.exception.AuthenticationException;
import com.btl.ltnc.common.exception.InvalidBidException;
import com.btl.ltnc.dao.AuctionDao;
import com.btl.ltnc.domain.Auction;
import com.btl.ltnc.domain.Bid;
import com.btl.ltnc.domain.Bidder;
import com.btl.ltnc.domain.Item;
import com.btl.ltnc.domain.Seller;
import com.btl.ltnc.factory.ItemCreators;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.locks.ReentrantLock;

/** Dieu phoi phien: khoa theo tung phien va thong bao observer. */
public class AuctionService {
    private final AuctionDao dao;
    private final Map<String, ReentrantLock> locks = new ConcurrentHashMap<>();
    private final List<AuctionObserver> observers = new CopyOnWriteArrayList<>();
    private int sequence = 100;

    public AuctionService(AuctionDao dao) {
        this.dao = dao;
    }

    public void addObserver(AuctionObserver observer) {
        observers.add(observer);
    }

    public synchronized Auction createAuction(Seller seller, String type, ItemSpec spec, double increment,
            LocalDateTime endTime) throws AuthenticationException {
        if (seller == null || !seller.isActive()) {
            throw new AuthenticationException("Tai khoan nguoi ban khong hop le hoac bi khoa");
        }
        if (endTime == null || !endTime.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("Thoi gian ket thuc phai o tuong lai");
        }
        Item item = ItemCreators.create(type, UUID.randomUUID().toString(), spec);
        do {
            sequence++;
        } while (dao.findById("AUC-" + sequence) != null);
        Auction auction = new Auction("AUC-" + sequence, item, seller, increment, endTime);
        registerAuction(auction);
        return auction;
    }

    public void registerAuction(Auction auction) {
        dao.save(auction);
        observers.forEach(o -> o.onAuctionChanged(auction));
    }

    public Bid placeBid(String auctionId, Bidder bidder, double amount)
            throws InvalidBidException, AuctionClosedException, AuthenticationException {
        ReentrantLock lock = lockFor(auctionId);
        lock.lock();
        try {
            Auction auction = require(auctionId);
            finishIfExpired(auction);
            Bid bid = auction.placeBid(bidder, amount);
            observers.forEach(o -> o.onNewBid(auctionId, bidder.getUsername(), amount));
            return bid;
        } finally {
            lock.unlock();
        }
    }

    public void startAuction(String auctionId) throws AuctionClosedException {
        changeStatus(auctionId, AuctionStatus.RUNNING);
    }

    public Bidder finishAuction(String auctionId) throws AuctionClosedException {
        return changeStatus(auctionId, AuctionStatus.FINISHED).getHighestBidder();
    }

    public void markAsPaid(String auctionId) throws AuctionClosedException {
        changeStatus(auctionId, AuctionStatus.PAID);
    }

    public void cancelAuction(String auctionId) throws AuctionClosedException {
        changeStatus(auctionId, AuctionStatus.CANCELED);
    }

    public Auction changeStatus(String auctionId, AuctionStatus target) throws AuctionClosedException {
        ReentrantLock lock = lockFor(auctionId);
        lock.lock();
        try {
            Auction auction = require(auctionId);
            auction.moveTo(target);
            observers.forEach(o -> o.onAuctionChanged(auction));
            return auction;
        } finally {
            lock.unlock();
        }
    }

    public void updateItem(String auctionId, String type, ItemSpec spec, double increment)
            throws AuctionClosedException {
        ReentrantLock lock = lockFor(auctionId);
        lock.lock();
        try {
            Auction auction = require(auctionId);
            auction.update(ItemCreators.create(type, auction.getItem().getItemId(), spec), increment);
            observers.forEach(o -> o.onAuctionChanged(auction));
        } finally {
            lock.unlock();
        }
    }

    public void deleteItem(String auctionId) throws AuctionClosedException {
        ReentrantLock lock = lockFor(auctionId);
        lock.lock();
        try {
            require(auctionId).requireOpen();
            dao.delete(auctionId);
            observers.forEach(o -> o.onAuctionDeleted(auctionId));
        } finally {
            lock.unlock();
        }
    }

    /** Dong moi phien RUNNING da het gio. */
    public void finishExpired() {
        for (Auction auction : dao.findAll()) {
            ReentrantLock lock = lockFor(auction.getAuctionId());
            lock.lock();
            try {
                finishIfExpired(auction);
            } catch (AuctionClosedException ex) {
                System.err.println("[Scheduler] " + ex.getMessage());
            } finally {
                lock.unlock();
            }
        }
    }

    private void finishIfExpired(Auction auction) throws AuctionClosedException {
        if (auction.getStatus() == AuctionStatus.RUNNING && auction.isExpired()) {
            auction.moveTo(AuctionStatus.FINISHED);
            observers.forEach(o -> o.onAuctionChanged(auction));
        }
    }

    public Auction require(String auctionId) throws AuctionClosedException {
        Auction auction = dao.findById(auctionId);
        if (auction == null) {
            throw new AuctionClosedException("Khong tim thay phien dau gia: " + auctionId);
        }
        return auction;
    }

    public List<Auction> getAllAuctions() {
        return dao.findAll();
    }

    private ReentrantLock lockFor(String auctionId) {
        return locks.computeIfAbsent(auctionId, k -> new ReentrantLock(true));
    }
}
