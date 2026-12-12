package com.btl.ltnc.domain;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.UUID;

/** Mot luot dat gia. */
public class Bid implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String bidId = UUID.randomUUID().toString();
    private final Bidder bidder;
    private final double amount;
    private final LocalDateTime timestamp = LocalDateTime.now();

    Bid(Bidder bidder, double amount) {
        this.bidder = bidder;
        this.amount = amount;
    }

    public String getBidId() {
        return bidId;
    }

    public Bidder getBidder() {
        return bidder;
    }

    public double getAmount() {
        return amount;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }
}
