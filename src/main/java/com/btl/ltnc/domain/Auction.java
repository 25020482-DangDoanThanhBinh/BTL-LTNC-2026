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
import java.util.Locale;

/** Phien dau gia: noi duy nhat giu luat dat gia va chuyen trang thai. */
public class Auction implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String auctionId;
    private final Seller seller;
    private final LocalDateTime endTime;
    private final List<Bid> bids = new ArrayList<>();
    private Item item;
    private double bidIncrement;
    private int revision;
    private AuctionStatus status = AuctionStatus.OPEN;

    public Auction(String auctionId, Item item, Seller seller, double bidIncrement, LocalDateTime endTime) {
        this.auctionId = auctionId;
        this.seller = seller;
        this.endTime = endTime;
        setDetails(item, bidIncrement);
    }

    private void setDetails(Item newItem, double increment) {
        if (!(increment > 0) || Double.isInfinite(increment)) {
            throw new IllegalArgumentException("Bước giá phải lớn hơn 0");
        }
        this.item = newItem;
        this.bidIncrement = increment;
    }

    public synchronized void update(Item newItem, double increment) throws AuctionClosedException {
        requireOpen();
        setDetails(newItem, increment);
        revision++;
    }

    /** Tang moi lan san pham duoc sua; dung de phat hien client sua tren ban cu. */
    public synchronized int getRevision() {
        return revision;
    }

    public synchronized void requireOpen() throws AuctionClosedException {
        if (status != AuctionStatus.OPEN) {
            throw new AuctionClosedException("Chỉ sửa hoặc xóa được phiên đang chờ bắt đầu");
        }
    }

    public synchronized Bid placeBid(Bidder bidder, double amount)
            throws InvalidBidException, AuctionClosedException, AuthenticationException {
        if (bidder == null || !bidder.isActive()) {
            throw new AuthenticationException("Tài khoản không hợp lệ hoặc đã bị khóa");
        }
        if (status != AuctionStatus.RUNNING) {
            throw new AuctionClosedException("Phiên đấu giá hiện không diễn ra");
        }
        if (isExpired()) {
            throw new AuctionClosedException("Phiên đấu giá đã hết thời gian");
        }
        if (seller.getUserId().equals(bidder.getUserId())) {
            throw new InvalidBidException("Người bán không thể tự đặt giá sản phẩm của mình");
        }
        if (!Double.isFinite(amount)) {
            throw new InvalidBidException("Số tiền đặt giá không hợp lệ");
        }
        double minNext = getCurrentPrice() + bidIncrement;
        if (amount < minNext) {
            throw new InvalidBidException("Giá đặt tối thiểu phải là "
                    + String.format(Locale.forLanguageTag("vi-VN"), "%,.0f VND", minNext));
        }
        if (amount > bidder.getBalance()) {
            throw new InvalidBidException("Số dư không đủ để đặt giá");
        }
        Bid bid = new Bid(bidder, amount);
        bids.add(bid);
        return bid;
    }

    public synchronized void moveTo(AuctionStatus next) throws AuctionClosedException {
        if (!status.canGoTo(next)) {
            throw new AuctionClosedException("Không thể chuyển phiên sang trạng thái này");
        }
        if (next == AuctionStatus.PAID && bids.isEmpty()) {
            throw new AuctionClosedException("Phiên không có người thắng để thanh toán");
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
