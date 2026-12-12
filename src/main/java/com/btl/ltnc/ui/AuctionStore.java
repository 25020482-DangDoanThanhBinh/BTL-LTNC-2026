package com.btl.ltnc.ui;

import com.btl.ltnc.common.AuctionDto;
import com.btl.ltnc.common.Event;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

/** Model phia client. Noi duy nhat chuyen su kien mang ve luong JavaFX. */
public class AuctionStore {
    private final ObservableList<AuctionDto> auctions = FXCollections.observableArrayList();
    private final ObservableList<String> log = FXCollections.observableArrayList();

    public ObservableList<AuctionDto> auctions() {
        return auctions;
    }

    public ObservableList<String> log() {
        return log;
    }

    public void receive(Event event) {
        Platform.runLater(() -> apply(event));
    }

    private void apply(Event event) {
        if (event instanceof Event.BidPlaced bid) {
            int i = indexOf(bid.auctionId());
            if (i >= 0) {
                auctions.set(i, auctions.get(i).withBid(bid.bidder(), bid.amount()));
            }
            log.add(bid.bidder() + " dat " + Formatters.money(bid.amount()) + " cho " + bid.auctionId());
        } else if (event instanceof Event.AuctionChanged changed) {
            AuctionDto auction = changed.auction();
            int i = indexOf(auction.id());
            if (i >= 0) {
                auctions.set(i, auction);
            } else {
                auctions.add(auction);
            }
            log.add(auction.id() + " -> " + auction.status());
        } else if (event instanceof Event.AuctionDeleted deleted) {
            int i = indexOf(deleted.auctionId());
            if (i >= 0) {
                auctions.remove(i);
            }
            log.add("Da xoa " + deleted.auctionId());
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
