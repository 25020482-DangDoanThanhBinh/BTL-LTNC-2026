package com.btl.ltnc.domain;

import com.btl.ltnc.common.AuctionStatus;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** May trang thai. */
public class AuctionStatusTest {
    @Test
    void testTransitions() {
        assertTrue(AuctionStatus.OPEN.canGoTo(AuctionStatus.RUNNING));
        assertTrue(AuctionStatus.FINISHED.canGoTo(AuctionStatus.PAID));
        assertFalse(AuctionStatus.OPEN.canGoTo(AuctionStatus.PAID));
        assertFalse(AuctionStatus.CANCELED.canGoTo(AuctionStatus.RUNNING));
        assertFalse(AuctionStatus.PAID.canGoTo(AuctionStatus.CANCELED));
    }
}
