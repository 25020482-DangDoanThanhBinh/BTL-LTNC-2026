package com.btl.ltnc.ui;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Nhat ky chi hien cap nhat cua phien dang xem. */
public class LogEntryTest {
    private static final List<LogEntry> LOG = List.of(
            new LogEntry("AUC-101", "nguoimua1 đặt 31.000.000 VND"),
            new LogEntry("AUC-102", "nguoimua2 đặt 35.000.000 VND"),
            new LogEntry("AUC-101", "Trạng thái phiên: Đã kết thúc"));

    @Test
    void testOnlyLinesOfTheSelectedAuction() {
        assertEquals("nguoimua1 đặt 31.000.000 VND\nTrạng thái phiên: Đã kết thúc", LogEntry.render(LOG, "AUC-101"));
        assertEquals("nguoimua2 đặt 35.000.000 VND", LogEntry.render(LOG, "AUC-102"));
    }

    @Test
    void testLimitIsPerAuction() {
        List<LogEntry> entries = new java.util.ArrayList<>();
        LogEntry.addLimited(entries, new LogEntry("A1", "a1-1"), 2);
        LogEntry.addLimited(entries, new LogEntry("A1", "a1-2"), 2);
        for (int i = 0; i < 10; i++) {
            LogEntry.addLimited(entries, new LogEntry("A2", "a2-" + i), 2);
        }
        assertEquals("a1-1\na1-2", LogEntry.render(entries, "A1"));
        assertEquals("a2-8\na2-9", LogEntry.render(entries, "A2"));
        LogEntry.addLimited(entries, new LogEntry("A1", "a1-3"), 2);
        assertEquals("a1-2\na1-3", LogEntry.render(entries, "A1"));
    }

    @Test
    void testNoSelectionOrNoLinesGivesEmptyText() {
        assertEquals("", LogEntry.render(LOG, null));
        assertEquals("", LogEntry.render(LOG, "AUC-999"));
        assertEquals("", LogEntry.render(List.of(), "AUC-101"));
    }
}
