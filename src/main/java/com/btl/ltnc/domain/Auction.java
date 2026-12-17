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
    private LocalDateTime endTime;
    private final List<Bid> bids = new ArrayList<>();
    private Item item;
    private double bidIncrement;
    private int revision;
    /** So lan da gia han; file du lieu cu khong co truong nay nen doc len la 0. */
    private int extensions;
    /** Null khi doc file du lieu viet truoc khi co tinh nang nay: luon di qua autos(). */
    private List<AutoBid> autoBids;
    private long autoSequence;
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

    private List<AutoBid> autos() {
        if (autoBids == null) {
            autoBids = new ArrayList<>();
        }
        return autoBids;
    }

    /** Dieu kien chung cho dat gia tay (auto = false) va bat dau gia tu dong (auto = true, amount la muc toi da). */
    private void requireCanBid(Bidder bidder, double amount, boolean auto)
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
            String money = String.format(Locale.forLanguageTag("vi-VN"), "%,.0f VND", minNext);
            throw new InvalidBidException(auto ? "Giá tối đa phải từ " + money + " trở lên"
                    : "Giá đặt tối thiểu phải là " + money);
        }
        if (amount > bidder.getBalance()) {
            throw new InvalidBidException(auto ? "Giá tối đa vượt quá số dư của bạn" : "Số dư không đủ để đặt giá");
        }
    }

    public synchronized Bid placeBid(Bidder bidder, double amount)
            throws InvalidBidException, AuctionClosedException, AuthenticationException {
        requireCanBid(bidder, amount, false);
        Bid bid = new Bid(bidder, amount);
        bids.add(bid);
        return bid;
    }

    /** Dang ky (hoac thay) muc toi da; dang ky lai tinh la dang ky moi nen mat thu tu uu tien khi hoa. */
    public synchronized void registerAutoBid(Bidder bidder, double maxAmount)
            throws InvalidBidException, AuctionClosedException, AuthenticationException {
        requireCanBid(bidder, maxAmount, true);
        autos().removeIf(a -> a.getBidder().getUserId().equals(bidder.getUserId()));
        autos().add(new AutoBid(bidder, maxAmount, ++autoSequence));
    }

    /** Tra ve true neu nguoi nay dang co lenh tu dong va da duoc go. */
    public synchronized boolean cancelAutoBid(Bidder bidder) {
        return bidder != null && autos().removeIf(a -> a.getBidder().getUserId().equals(bidder.getUserId()));
    }

    public synchronized List<AutoBid> getAutoBids() {
        return List.copyOf(autos());
    }

    /**
     * Cho cac lenh tu dong phan ung voi gia hien tai; tra ve gia moi dat (hoac null neu khong co gi thay doi).
     * Nguoi co muc toi da cao nhat thang (hoa thi nguoi dang ky som hon thang) voi gia
     * min(toi da cua nguoi thang, toi da cua nguoi thu hai + buoc gia), tinh mot lan, khong lap tung buoc gia.
     * Neu nguoi thang chua dan dau thi nguoi dan dau hien tai (dat tay) cung la doi thu o muc gia hien tai.
     */
    public synchronized Bid resolveAutoBids() {
        if (status != AuctionStatus.RUNNING || isExpired()) {
            return null;
        }
        AutoBid winner = null;
        for (AutoBid candidate : autos()) {
            if (candidate.getBidder().isActive() && (winner == null || candidate.beats(winner))) {
                winner = candidate;
            }
        }
        if (winner == null) {
            return null;
        }
        double rival = -1;
        for (AutoBid other : autos()) {
            if (other != winner && other.getBidder().isActive()) {
                rival = Math.max(rival, other.getMaxAmount());
            }
        }
        double price = getCurrentPrice();
        Bidder leader = getHighestBidder();
        boolean winnerLeads = leader != null && leader.getUserId().equals(winner.getBidder().getUserId());
        if (winnerLeads && rival < 0) {
            return null;
        }
        double base = winnerLeads ? rival : Math.max(price, rival);
        double target = Math.min(winner.getMaxAmount(), base + bidIncrement);
        if (target < price + bidIncrement) {
            return null;
        }
        Bid bid = new Bid(winner.getBidder(), target);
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

    /**
     * Anti-sniping: neu gia vua dat roi vao khoang cuoi phien thi doi gio ket thuc.
     * Goi trong cung khoa phien voi viec dat gia. Tra ve true neu da gia han.
     */
    public synchronized boolean extendIfNearEnd(SnipePolicy policy, LocalDateTime bidTime) {
        if (status != AuctionStatus.RUNNING || extensions >= policy.maxExtensions()) {
            return false;
        }
        if (bidTime.isBefore(endTime.minus(policy.window()))) {
            return false;
        }
        endTime = endTime.plus(policy.extension());
        extensions++;
        return true;
    }

    public synchronized int getExtensions() {
        return extensions;
    }

    public synchronized boolean isExpired() {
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

    public synchronized LocalDateTime getEndTime() {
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
