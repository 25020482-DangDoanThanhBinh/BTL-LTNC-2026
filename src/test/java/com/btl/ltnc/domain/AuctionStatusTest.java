package com.btl.ltnc.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.btl.ltnc.common.AuctionStatus;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * Kiem thu may trang thai AuctionStatus bang bang day du 5 x 5 = 25 cap (tu, den).
 *
 * <p>Chi 5 buoc hop le: OPEN -> RUNNING, OPEN -> CANCELED, RUNNING -> FINISHED,
 * RUNNING -> CANCELED, FINISHED -> PAID. Moi cap con lai, ke ca dung yen mot cho, deu bi chan.
 */
class AuctionStatusTest {

    @ParameterizedTest(name = "{0} -> {1}: {2}")
    @CsvSource({
        "OPEN,     OPEN,     false",
        "OPEN,     RUNNING,  true",
        "OPEN,     FINISHED, false",
        "OPEN,     PAID,     false",
        "OPEN,     CANCELED, true",
        "RUNNING,  OPEN,     false",
        "RUNNING,  RUNNING,  false",
        "RUNNING,  FINISHED, true",
        "RUNNING,  PAID,     false",
        "RUNNING,  CANCELED, true",
        "FINISHED, OPEN,     false",
        "FINISHED, RUNNING,  false",
        "FINISHED, FINISHED, false",
        "FINISHED, PAID,     true",
        "FINISHED, CANCELED, false",
        "PAID,     OPEN,     false",
        "PAID,     RUNNING,  false",
        "PAID,     FINISHED, false",
        "PAID,     PAID,     false",
        "PAID,     CANCELED, false",
        "CANCELED, OPEN,     false",
        "CANCELED, RUNNING,  false",
        "CANCELED, FINISHED, false",
        "CANCELED, PAID,     false",
        "CANCELED, CANCELED, false",
    })
    void testTransitionMatrix(AuctionStatus from, AuctionStatus to, boolean allowed) {
        assertEquals(allowed, from.canGoTo(to));
    }

    /** PAID va CANCELED la trang thai cuoi: khong di dau duoc nua. */
    @ParameterizedTest
    @EnumSource(AuctionStatus.class)
    void testTerminalStatesHaveNoExit(AuctionStatus next) {
        assertFalse(AuctionStatus.PAID.canGoTo(next));
        assertFalse(AuctionStatus.CANCELED.canGoTo(next));
    }
}
