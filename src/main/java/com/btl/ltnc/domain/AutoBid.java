package com.btl.ltnc.domain;

import java.io.Serializable;

/** Mot lenh dau gia tu dong: nguoi mua, muc toi da va thu tu dang ky (de phan hoa). */
public final class AutoBid implements Serializable {
    private static final long serialVersionUID = 1L;
    private final Bidder bidder;
    private final double maxAmount;
    private final long sequence;

    AutoBid(Bidder bidder, double maxAmount, long sequence) {
        this.bidder = bidder;
        this.maxAmount = maxAmount;
        this.sequence = sequence;
    }

    public Bidder getBidder() {
        return bidder;
    }

    public double getMaxAmount() {
        return maxAmount;
    }

    /** So nho hon nghia la dang ky som hon. */
    public long getSequence() {
        return sequence;
    }

    boolean beats(AutoBid other) {
        return maxAmount > other.maxAmount || (maxAmount == other.maxAmount && sequence < other.sequence);
    }
}
