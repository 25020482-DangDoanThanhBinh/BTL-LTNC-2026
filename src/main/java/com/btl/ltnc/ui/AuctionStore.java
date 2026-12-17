package com.btl.ltnc.ui;

import com.btl.ltnc.common.AuctionDto;
import com.btl.ltnc.common.Event;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

/** Model phia client. Noi duy nhat chuyen su kien mang ve luong JavaFX. */
public class AuctionStore {
    private final ObservableList<AuctionDto> auctions = FXCollections.observableArrayList();
    private final ObservableList<LogEntry> log = FXCollections.observableArrayList();
    private final BidHistory history = new BidHistory();
    /** Phien -> muc toi da ma nguoi dung da bat trong lan dang nhap nay (server moi la noi giu lenh). */
    private final Map<String, Double> autoBids = new HashMap<>();

    private static final int LOG_LIMIT = 200; // moi phien
    private final BooleanProperty offline = new SimpleBooleanProperty();
    private final List<Event> buffered = new ArrayList<>();
    private boolean loading;

    /** Giu lai su kien den trong luc dang tai danh sach de khong bi ghi de boi du lieu cu. */
    public void beginLoad() {
        loading = true;
    }

    public void finishLoad(List<AuctionDto> loaded) {
        if (loaded != null) {
            auctions.setAll(loaded);
            loaded.forEach(a -> history.baseline(a.id(), a.currentPrice()));
        }
        loading = false;
        buffered.forEach(this::apply);
        buffered.clear();
    }

    public ObservableList<AuctionDto> auctions() {
        return auctions;
    }

    public BooleanProperty offline() {
        return offline;
    }

    /** Goi tu luong mang khi mat ket noi. */
    public void disconnected() {
        Platform.runLater(() -> offline.set(true));
    }

    private void addLog(String auctionId, String line) {
        LogEntry.addLimited(log, new LogEntry(auctionId, line), LOG_LIMIT);
    }

    public ObservableList<LogEntry> log() {
        return log;
    }

    public Map<String, Double> autoBids() {
        return autoBids;
    }

    public BidHistory history() {
        return history;
    }

    public void receive(Event event) {
        Platform.runLater(() -> {
            if (loading) {
                buffered.add(event);
            } else {
                apply(event);
            }
        });
    }

    private void apply(Event event) {
        if (event instanceof Event.BidPlaced bid) {
            int i = indexOf(bid.auctionId());
            if (i >= 0 && bid.amount() > auctions.get(i).currentPrice()) {
                history.add(bid.auctionId(), bid.amount());
                auctions.set(i, auctions.get(i).withBid(bid.bidder(), bid.amount()));
            }
            addLog(bid.auctionId(), bid.bidder() + " đặt " + Formatters.money(bid.amount()));
        } else if (event instanceof Event.AuctionChanged changed) {
            AuctionDto auction = changed.auction();
            int i = indexOf(auction.id());
            AuctionDto before = i >= 0 ? auctions.get(i) : null;
            if (i >= 0) {
                auctions.set(i, auction);
            } else {
                auctions.add(auction);
                history.baseline(auction.id(), auction.currentPrice());
            }
            if (before != null && before.status() == auction.status() && auction.endTime().isAfter(before.endTime())) {
                addLog(auction.id(), "Phiên được gia hạn đến " + Formatters.time(auction.endTime()));
            } else {
                addLog(auction.id(), "Trạng thái phiên: " + Formatters.status(auction.status()));
            }
        } else if (event instanceof Event.AuctionDeleted deleted) {
            int i = indexOf(deleted.auctionId());
            if (i >= 0) {
                auctions.remove(i);
            }
            history.remove(deleted.auctionId());
            addLog(deleted.auctionId(), "Phiên đã bị xóa");
        }
    }

    public int indexOf(String id) {
        for (int i = 0; i < auctions.size(); i++) {
            if (auctions.get(i).id().equals(id)) {
                return i;
            }
        }
        return -1;
    }
}
