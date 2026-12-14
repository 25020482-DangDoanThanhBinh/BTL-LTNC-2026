package com.btl.ltnc.ui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Gia theo thoi gian cua tung phien, tinh tu luc client bat dau theo doi (khong phai toan bo lich su). */
public final class BidHistory {
    private static final int LIMIT = 500;
    private final Map<String, List<Double>> prices = new HashMap<>();

    /** Diem dau: gia luc bat dau theo doi. Chi ghi neu phien chua co du lieu. */
    public void baseline(String auctionId, double price) {
        List<Double> list = prices.computeIfAbsent(auctionId, id -> new ArrayList<>());
        if (list.isEmpty()) {
            list.add(price);
        }
    }

    /** Them gia moi neu cao hon gia cuoi (su kien cu hoac trung bi bo qua). */
    public void add(String auctionId, double amount) {
        List<Double> list = prices.computeIfAbsent(auctionId, id -> new ArrayList<>());
        if (!list.isEmpty() && amount <= list.get(list.size() - 1)) {
            return;
        }
        list.add(amount);
        if (list.size() > LIMIT) {
            list.remove(0);
        }
    }

    /** Ban sao cac gia da ghi, theo thu tu thoi gian; rong neu chua biet gi ve phien. */
    public List<Double> prices(String auctionId) {
        return new ArrayList<>(prices.getOrDefault(auctionId, List.of()));
    }

    public void remove(String auctionId) {
        prices.remove(auctionId);
    }
}
