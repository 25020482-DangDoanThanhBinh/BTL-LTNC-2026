package com.btl.ltnc.ui;

import java.util.List;

/** Mot dong nhat ky cua mot phien; khong phu thuoc JavaFX nen test duoc. */
public record LogEntry(String auctionId, String text) {
    /** Them mot dong; moi phien giu toi da limit dong gan nhat, dong cu nhat cua phien do bi bo. */
    public static void addLimited(List<LogEntry> entries, LogEntry entry, int limit) {
        int count = 0;
        int oldest = -1;
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).auctionId().equals(entry.auctionId())) {
                if (oldest < 0) {
                    oldest = i;
                }
                count++;
            }
        }
        if (count >= limit) {
            entries.remove(oldest);
        }
        entries.add(entry);
    }

    /** Chi lay cac dong cua phien dang xem, moi dong mot hang. auctionId null thi tra ve chuoi rong. */
    public static String render(List<LogEntry> entries, String auctionId) {
        if (auctionId == null) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        for (LogEntry entry : entries) {
            if (auctionId.equals(entry.auctionId())) {
                if (out.length() > 0) {
                    out.append('\n');
                }
                out.append(entry.text());
            }
        }
        return out.toString();
    }
}
