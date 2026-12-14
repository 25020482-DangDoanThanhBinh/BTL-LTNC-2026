package com.btl.ltnc.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.btl.ltnc.common.AuctionStatus;
import com.btl.ltnc.common.ItemSpec;
import com.btl.ltnc.common.exception.AuctionClosedException;
import com.btl.ltnc.common.exception.AuthenticationException;
import com.btl.ltnc.common.exception.InvalidBidException;
import com.btl.ltnc.factory.ItemCreators;
import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Kiem thu truc tiep lop domain Auction (khong qua AuctionService).
 *
 * <p>Auction la noi duy nhat giu luat dat gia, nen moi nhanh cua placeBid va moveTo duoc kiem o day,
 * dac biet cac gia tri bien: dung bang muc toi thieu, thieu 1 dong, dung bang so du.
 */
class AuctionTest {
    private static final double START = 1_000_000;
    private static final double STEP = 100_000;

    private static Seller seller;
    private static Bidder alice;
    private static Bidder bob;
    private Auction auction;

    @BeforeAll
    static void createUsers() {
        // Tao mot lan vi constructor User bam mat khau PBKDF2 kha cham.
        seller = new Seller("S1", "seller", "1234", "s@gmail.com");
        alice = new Bidder("B1", "alice", "1234", "a@gmail.com", 2_000_000);
        bob = new Bidder("B2", "bob", "1234", "b@gmail.com", 2_000_000);
    }

    @BeforeEach
    void setUp() throws Exception {
        alice.setActive(true);
        auction = newAuction(LocalDateTime.now().plusHours(1));
        auction.moveTo(AuctionStatus.RUNNING);
    }

    private static Auction newAuction(LocalDateTime end) {
        Item item = ItemCreators.create("ELECTRONICS", "I1",
                new ItemSpec("Laptop", "", START, Map.of("brand", "Dell", "warrantyMonths", "12")));
        return new Auction("A1", item, seller, STEP, end);
    }

    @Test
    void testNoBidMeansStartingPriceAndNoWinner() {
        assertEquals(START, auction.getCurrentPrice());
        assertNull(auction.getHighestBidder());
    }

    @Test
    void testBidExactlyAtMinimumIsAccepted() throws Exception {
        auction.placeBid(alice, START + STEP);
        assertEquals(START + STEP, auction.getCurrentPrice());
        assertEquals("alice", auction.getHighestBidder().getUsername());
    }

    @Test
    void testBidOneBelowMinimumIsRejectedWithMinimumInMessage() {
        InvalidBidException e = assertThrows(InvalidBidException.class,
                () -> auction.placeBid(alice, START + STEP - 1));
        assertTrue(e.getMessage().contains("Giá đặt tối thiểu"));
        assertTrue(auction.getBids().isEmpty(), "bid bi tu choi khong duoc ghi");
    }

    @Test
    void testNextMinimumFollowsCurrentPrice() throws Exception {
        auction.placeBid(alice, START + STEP);
        assertThrows(InvalidBidException.class, () -> auction.placeBid(bob, START + STEP + STEP / 2));
        auction.placeBid(bob, START + 2 * STEP);
        assertEquals("bob", auction.getHighestBidder().getUsername());
        assertEquals(2, auction.getBids().size());
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, -1, 0})
    void testNonsenseAmountsAreRejected(double amount) {
        assertThrows(InvalidBidException.class, () -> auction.placeBid(alice, amount));
    }

    @Test
    void testBidUpToBalanceIsAcceptedButNotAbove() throws Exception {
        assertThrows(InvalidBidException.class, () -> auction.placeBid(alice, alice.getBalance() + 1));
        auction.placeBid(alice, alice.getBalance());
        assertEquals(alice.getBalance(), auction.getCurrentPrice());
    }

    @Test
    void testSellerCannotBidOnOwnAuction() {
        Bidder sellerAsBidder = new Bidder(seller.getUserId(), "seller2", "1234", "x@gmail.com", 9_000_000);
        assertThrows(InvalidBidException.class, () -> auction.placeBid(sellerAsBidder, START + STEP));
    }

    @Test
    void testNullOrLockedBidderIsAuthenticationError() {
        assertThrows(AuthenticationException.class, () -> auction.placeBid(null, START + STEP));
        alice.setActive(false);
        assertThrows(AuthenticationException.class, () -> auction.placeBid(alice, START + STEP));
    }

    @Test
    void testBidOnOpenAuctionIsClosedError() {
        Auction open = newAuction(LocalDateTime.now().plusHours(1));
        assertThrows(AuctionClosedException.class, () -> open.placeBid(alice, START + STEP));
    }

    @Test
    void testBidAfterEndTimeIsClosedError() throws Exception {
        Auction expired = newAuction(LocalDateTime.now().minusSeconds(1));
        expired.moveTo(AuctionStatus.RUNNING);
        AuctionClosedException e = assertThrows(AuctionClosedException.class,
                () -> expired.placeBid(alice, START + STEP));
        assertTrue(e.getMessage().contains("hết thời gian"));
    }

    @Test
    void testInvalidTransitionKeepsStatus() {
        assertThrows(AuctionClosedException.class, () -> auction.moveTo(AuctionStatus.OPEN));
        assertThrows(AuctionClosedException.class, () -> auction.moveTo(AuctionStatus.PAID));
        assertEquals(AuctionStatus.RUNNING, auction.getStatus());
    }

    @Test
    void testPaidNeedsAWinner() throws Exception {
        auction.moveTo(AuctionStatus.FINISHED);
        AuctionClosedException e = assertThrows(AuctionClosedException.class,
                () -> auction.moveTo(AuctionStatus.PAID));
        assertTrue(e.getMessage().contains("không có người thắng"));
        assertEquals(AuctionStatus.FINISHED, auction.getStatus());
    }

    @Test
    void testPaidWithWinner() throws Exception {
        auction.placeBid(alice, START + STEP);
        auction.moveTo(AuctionStatus.FINISHED);
        auction.moveTo(AuctionStatus.PAID);
        assertEquals(AuctionStatus.PAID, auction.getStatus());
        assertThrows(AuctionClosedException.class, () -> auction.placeBid(bob, START + 3 * STEP));
    }

    @Test
    void testUpdateOnlyWhileOpenAndBumpsRevision() throws Exception {
        Auction open = newAuction(LocalDateTime.now().plusHours(1));
        open.update(open.getItem(), 2 * STEP);
        assertEquals(1, open.getRevision());
        assertEquals(2 * STEP, open.getBidIncrement());
        assertThrows(AuctionClosedException.class, () -> auction.update(auction.getItem(), STEP));
    }

    @ParameterizedTest
    @ValueSource(doubles = {0, -1, Double.NaN, Double.POSITIVE_INFINITY})
    void testIncrementMustBePositiveAndFinite(double increment) {
        Item item = auction.getItem();
        LocalDateTime end = LocalDateTime.now().plusHours(1);
        assertThrows(IllegalArgumentException.class, () -> new Auction("A2", item, seller, increment, end));
    }
}
