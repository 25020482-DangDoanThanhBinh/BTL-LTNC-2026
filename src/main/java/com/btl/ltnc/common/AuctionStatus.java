package com.btl.ltnc.common;

/** Trang thai phien va cac buoc chuyen hop le. */
public enum AuctionStatus {
    OPEN, RUNNING, FINISHED, PAID, CANCELED;

    public boolean canGoTo(AuctionStatus next) {
        return switch (this) {
            case OPEN -> next == RUNNING || next == CANCELED;
            case RUNNING -> next == FINISHED || next == CANCELED;
            case FINISHED -> next == PAID;
            default -> false;
        };
    }
}
