package com.btl.ltnc.ui;

import com.btl.ltnc.common.AuctionStatus;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Quy tac hien thi. */
public class HintsTest {
    @Test
    void testEveryDisabledBidHasReason() {
        assertNull(Hints.bidBlocked(AuctionStatus.RUNNING, "BIDDER", false, false));
        assertNotNull(Hints.bidBlocked(AuctionStatus.RUNNING, "BIDDER", true, false));
        assertNotNull(Hints.bidBlocked(AuctionStatus.RUNNING, "BIDDER", false, true));
        assertNotNull(Hints.bidBlocked(AuctionStatus.RUNNING, "SELLER", false, false));
        assertNotNull(Hints.bidBlocked(null, "BIDDER", false, false));
        for (AuctionStatus status : AuctionStatus.values()) {
            if (status != AuctionStatus.RUNNING) {
                assertNotNull(Hints.bidBlocked(status, "BIDDER", false, false));
            }
        }
    }

    @Test
    void testTypedAmountIsNotOverwritten() {
        assertTrue(Hints.untouched("30.500.000", "30.500.000"));
        assertTrue(Hints.untouched("", "30.500.000"));
        assertFalse(Hints.untouched("35.000.000", "30.500.000"));
    }

    @Test
    void testCountdown() {
        assertEquals("Còn 12 phút 30 giây", Hints.countdown(Duration.ofSeconds(750)));
        assertEquals("Còn 1 giờ 0 phút 5 giây", Hints.countdown(Duration.ofSeconds(3605)));
        assertEquals("Còn 1 giây", Hints.countdown(Duration.ofMillis(200)));
        assertEquals("Đã hết giờ, đang chốt phiên…", Hints.countdown(Duration.ZERO));
    }
}
