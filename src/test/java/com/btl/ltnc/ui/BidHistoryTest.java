package com.btl.ltnc.ui;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Kiem thu BidHistory: du lieu bieu do gia theo tung phien. */
public class BidHistoryTest {
    @Test
    void testUnknownAuctionHasNoPoints() {
        assertTrue(new BidHistory().prices("AUC-1").isEmpty());
    }

    @Test
    void testBaselineThenBidsKeepOrder() {
        BidHistory history = new BidHistory();
        history.baseline("AUC-1", 100);
        history.add("AUC-1", 150);
        history.add("AUC-1", 200);
        assertEquals(List.of(100.0, 150.0, 200.0), history.prices("AUC-1"));
    }

    @Test
    void testBaselineIsIgnoredWhenAlreadyKnown() {
        BidHistory history = new BidHistory();
        history.baseline("AUC-1", 100);
        history.add("AUC-1", 150);
        history.baseline("AUC-1", 999);
        assertEquals(List.of(100.0, 150.0), history.prices("AUC-1"));
    }

    @Test
    void testLowerOrEqualPriceIsIgnored() {
        BidHistory history = new BidHistory();
        history.baseline("AUC-1", 100);
        history.add("AUC-1", 150);
        history.add("AUC-1", 150);
        history.add("AUC-1", 120);
        assertEquals(List.of(100.0, 150.0), history.prices("AUC-1"));
    }

    @Test
    void testAuctionsAreSeparatedAndRemovable() {
        BidHistory history = new BidHistory();
        history.baseline("A", 1);
        history.baseline("B", 5);
        history.add("A", 2);
        assertEquals(List.of(1.0, 2.0), history.prices("A"));
        assertEquals(List.of(5.0), history.prices("B"));
        history.remove("A");
        assertTrue(history.prices("A").isEmpty());
        assertEquals(List.of(5.0), history.prices("B"));
    }

    @Test
    void testReturnedListIsACopyAndSizeIsCapped() {
        BidHistory history = new BidHistory();
        history.baseline("A", 0);
        history.prices("A").add(99.0);
        assertEquals(1, history.prices("A").size());
        for (int i = 1; i <= 600; i++) {
            history.add("A", i);
        }
        assertEquals(500, history.prices("A").size());
        assertEquals(600.0, history.prices("A").get(499));
    }
}
