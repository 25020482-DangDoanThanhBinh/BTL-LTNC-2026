package com.btl.ltnc.domain;

import com.btl.ltnc.common.AuctionStatus;
import com.btl.ltnc.common.exception.AuctionClosedException;
import com.btl.ltnc.common.exception.AuthenticationException;
import com.btl.ltnc.common.exception.InvalidBidException;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Phien dau gia: noi duy nhat giu luat dat gia va chuyen trang thai. */
public class Auction implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String auctionId;
    private final Seller seller;
    private final LocalDateTime endTime;
    private final List<Bid> bids = new ArrayList<>();
    private Item item;
    private double bidIncrement;
    private AuctionStatus status = AuctionStatus.OPEN;

    public Auction(String auctionId, Item item, Seller seller, double bidIncrement, LocalDateTime endTime) {
        this.auctionId = auctionId;
        this.seller = seller;
        this.endTime = endTime;
        setDetails(item, bidIncrement);
    }

    private void setDetails(Item newItem, double increment) {
        if (!(increment > 0) || Double.isInfinite(increment)) {
            throw new IllegalArgumentException("Buoc gia phai lon hon 0");
        }
        this.item = newItem;
        this.bidIncrement = increment;
    }

    public synchronized void update(Item newItem, double increment) throws AuctionClosedException {
        requireOpen();
        setDetails(newItem, increment);
    }

    public synchronized void requireOpen() throws AuctionClosedException {
        if (status != AuctionStatus.OPEN) {
            throw new AuctionClosedException("Chi sua/xoa duoc phien o trang thai OPEN");
        }
    }

    public synchronized Bid placeBid(Bidder bidder, double amount)
            throws InvalidBidException, AuctionClosedException, AuthenticationException {
        if (bidder == null || !bidder.isActive()) {
            throw new AuthenticationException("Tai khoan khong hop le hoac da bi khoa");
        }
        if (status != AuctionStatus.RUNNING) {
            throw new AuctionClosedException("Phien dau gia khong o trang thai RUNNING (hien tai: " + status + ")");
        }
        if (isExpired()) {
            throw new AuctionClosedException("Phien dau gia da het thoi gian");
        }
        if (seller.getUserId().equals(bidder.getUserId())) {
            throw new InvalidBidException("Nguoi ban khong the tu dat gia san pham cua minh");
        }
        if (!Double.isFinite(amount)) {
            throw new InvalidBidException("So tien dat gia khong hop le");
        }
        double minNext = getCurrentPrice() + bidIncrement;
        if (amount < minNext) {
            throw new InvalidBidException("Gia dat toi thieu phai la " + String.format("%.0f", minNext));
        }
        if (amount > bidder.getBalance()) {
            throw new InvalidBidException("So du khong du de dat gia");
        }
        Bid bid = new Bid(bidder, amount);
        bids.add(bid);
        return bid;
    }

    public synchronized void moveTo(AuctionStatus next) throws AuctionClosedException {
        if (!status.canGoTo(next)) {
            throw new AuctionClosedException("Khong the chuyen tu " + status + " sang " + next);
        }
        if (next == AuctionStatus.PAID && bids.isEmpty()) {
            throw new AuctionClosedException("Phien khong co nguoi thang de thanh toan");
        }
        status = next;
    }

    public boolean isExpired() {
        return !LocalDateTime.now().isBefore(endTime);
    }

    public String getAuctionId() {
        return auctionId;
    }

    public synchronized Item getItem() {
        return item;
    }

    public Seller getSeller() {
        return seller;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public synchronized double getBidIncrement() {
        return bidIncrement;
    }

    public synchronized AuctionStatus getStatus() {
        return status;
    }

    public synchronized List<Bid> getBids() {
        return List.copyOf(bids);
    }

    public synchronized double getCurrentPrice() {
        return bids.isEmpty() ? item.getStartingPrice() : bids.get(bids.size() - 1).getAmount();
    }

    public synchronized Bidder getHighestBidder() {
        return bids.isEmpty() ? null : bids.get(bids.size() - 1).getBidder();
    }

    private synchronized void writeObject(ObjectOutputStream out) throws IOException {
        out.defaultWriteObject();
    }
}
