package com.btl.ltnc.service;

import com.btl.ltnc.common.AuctionStatus;
import com.btl.ltnc.common.ItemSpec;
import com.btl.ltnc.common.exception.AuctionClosedException;
import com.btl.ltnc.common.exception.AuthenticationException;
import com.btl.ltnc.common.exception.InvalidBidException;
import com.btl.ltnc.common.exception.StaleDataException;
import com.btl.ltnc.dao.AuctionDao;
import com.btl.ltnc.domain.Auction;
import com.btl.ltnc.domain.Bid;
import com.btl.ltnc.domain.Bidder;
import com.btl.ltnc.domain.Item;
import com.btl.ltnc.domain.Seller;
import com.btl.ltnc.domain.SnipePolicy;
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
    private final SnipePolicy snipePolicy;
    private int sequence = 100;

    public AuctionService(AuctionDao dao) {
        this(dao, SnipePolicy.DEFAULT);
    }

    public AuctionService(AuctionDao dao, SnipePolicy snipePolicy) {
        this.dao = dao;
        this.snipePolicy = snipePolicy;
    }

    public void addObserver(AuctionObserver observer) {
        observers.add(observer);
    }

    public synchronized Auction createAuction(Seller seller, String type, ItemSpec spec, double increment,
            LocalDateTime endTime) throws AuthenticationException {
        if (seller == null || !seller.isActive()) {
            throw new AuthenticationException("Tài khoản người bán không hợp lệ hoặc bị khóa");
        }
        if (endTime == null || !endTime.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("Thời gian kết thúc phải ở tương lai");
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
            settle(auction, bid);
            return bid;
        } finally {
            lock.unlock();
        }
    }

    /** Bat gia tu dong cho nguoi mua; neu da du dieu kien thi co the dat gia ngay. */
    public void setAutoBid(String auctionId, Bidder bidder, double maxAmount)
            throws InvalidBidException, AuctionClosedException, AuthenticationException {
        ReentrantLock lock = lockFor(auctionId);
        lock.lock();
        try {
            Auction auction = require(auctionId);
            finishIfExpired(auction);
            auction.registerAutoBid(bidder, maxAmount);
            settle(auction, null);
        } finally {
            lock.unlock();
        }
    }

    public void cancelAutoBid(String auctionId, Bidder bidder) throws InvalidBidException, AuctionClosedException {
        ReentrantLock lock = lockFor(auctionId);
        lock.lock();
        try {
            if (!require(auctionId).cancelAutoBid(bidder)) {
                throw new InvalidBidException("Bạn chưa bật đấu giá tự động cho phiên này");
            }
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
        try {
            return changeStatus(auctionId, null, target);
        } catch (StaleDataException impossible) {
            throw new IllegalStateException(impossible); // khong co expected thi khong the lech
        }
    }

    /**
     * Chi chuyen neu phien con dung trang thai ma client dang nhin thay (kiem tra trong cung khoa).
     * expected = null: khong kiem tra (dung cho tac vu noi bo cua server).
     */
    public Auction changeStatus(String auctionId, AuctionStatus expected, AuctionStatus target)
            throws AuctionClosedException, StaleDataException {
        ReentrantLock lock = lockFor(auctionId);
        lock.lock();
        try {
            Auction auction = require(auctionId);
            if (expected != null && auction.getStatus() != expected) {
                throw new StaleDataException("Trạng thái phiên đã được người khác thay đổi. "
                        + "Vui lòng xem lại phiên trước khi thao tác.");
            }
            auction.moveTo(target);
            observers.forEach(o -> o.onAuctionChanged(auction));
            return auction;
        } finally {
            lock.unlock();
        }
    }

    /** Chi ap dung neu client dang sua dung phien ban hien tai (kiem tra trong cung khoa). */
    public void updateItem(String auctionId, String type, ItemSpec spec, double increment, int expectedRevision)
            throws AuctionClosedException, StaleDataException {
        ReentrantLock lock = lockFor(auctionId);
        lock.lock();
        try {
            Auction auction = require(auctionId);
            auction.requireOpen();
            requireRevision(auction, expectedRevision);
            auction.update(ItemCreators.create(type, auction.getItem().getItemId(), spec), increment);
            observers.forEach(o -> o.onAuctionChanged(auction));
        } finally {
            lock.unlock();
        }
    }

    private static void requireRevision(Auction auction, int expectedRevision) throws StaleDataException {
        if (auction.getRevision() != expectedRevision) {
            throw new StaleDataException("Phiên đấu giá đã được người khác cập nhật. "
                    + "Vui lòng tải dữ liệu mới trước khi tiếp tục.");
        }
    }

    /** Chi xoa neu client dang nhin dung phien ban hien tai (kiem tra trong cung khoa, truoc khi xoa). */
    public void deleteItem(String auctionId, int expectedRevision)
            throws AuctionClosedException, StaleDataException {
        ReentrantLock lock = lockFor(auctionId);
        lock.lock();
        try {
            Auction auction = require(auctionId);
            auction.requireOpen();
            requireRevision(auction, expectedRevision);
            dao.delete(auctionId);
            locks.remove(auctionId); // luong dang cho khoa cu se thay phien khong con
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

    /**
     * Viec con lai sau khi co gia moi hoac lenh tu dong moi, van trong khoa phien: lenh tu dong phan ung,
     * roi gia han neu gia cuoi cung den sat gio ket thuc. placed la gia vua dat tay (null neu khong co).
     */
    private void settle(Auction auction, Bid placed) {
        Bid last = placed;
        Bid auto = auction.resolveAutoBids();
        if (auto != null) {
            String name = auto.getBidder().getUsername();
            observers.forEach(o -> o.onNewBid(auction.getAuctionId(), name, auto.getAmount()));
            last = auto;
        }
        if (last != null && auction.extendIfNearEnd(snipePolicy, last.getTimestamp())) {
            observers.forEach(o -> o.onAuctionChanged(auction));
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
            throw new AuctionClosedException("Không tìm thấy phiên đấu giá: " + auctionId);
        }
        return auction;
    }

    public List<Auction> getAllAuctions() {
        return dao.findAll();
    }

    private ReentrantLock lockFor(String auctionId) {
        if (dao.findById(auctionId) == null) {
            return new ReentrantLock(); // ma khong ton tai: khong luu vao map, require() se bao loi
        }
        return locks.computeIfAbsent(auctionId, k -> new ReentrantLock(true));
    }
}
