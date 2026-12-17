package com.btl.ltnc.service;

import com.btl.ltnc.common.AuctionStatus;
import com.btl.ltnc.common.ItemSpec;
import com.btl.ltnc.common.exception.AuctionClosedException;
import com.btl.ltnc.common.exception.AuthenticationException;
import com.btl.ltnc.common.exception.InvalidBidException;
import com.btl.ltnc.dao.InMemoryAuctionDao;
import com.btl.ltnc.domain.Auction;
import com.btl.ltnc.domain.Bid;
import com.btl.ltnc.domain.Bidder;
import com.btl.ltnc.domain.Seller;
import com.btl.ltnc.factory.ItemCreators;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Dau gia tu dong. Gia khoi diem 1.000.000, buoc gia 100.000 (tru khi test noi khac). */
public class AutoBidTest {
    private static final double START = 1_000_000;
    private static final double STEP = 100_000;
    private AuctionService service;
    private Seller seller;
    private Bidder a;
    private Bidder b;
    private Bidder c;

    @BeforeEach
    void setUp() {
        service = new AuctionService(new InMemoryAuctionDao());
        seller = new Seller("S01", "seller", "1234", "s@gmail.com");
        a = new Bidder("B01", "a", "1234", "a@gmail.com", 1e12);
        b = new Bidder("B02", "b", "1234", "b@gmail.com", 1e12);
        c = new Bidder("B03", "c", "1234", "c@gmail.com", 1e12);
    }

    private Auction running(double start, double step, LocalDateTime end) throws Exception {
        var item = ItemCreators.create("ART", "I1", new ItemSpec("Tranh", "", start,
                Map.of("artist", "A", "yearCreated", "2000")));
        Auction auction = new Auction("AUC-A", item, seller, step, end);
        service.registerAuction(auction);
        service.startAuction("AUC-A");
        return auction;
    }

    private Auction running() throws Exception {
        return running(START, STEP, LocalDateTime.now().plusHours(1));
    }

    @Test
    void testFirstAutoBidderBidsOneStepAboveStart() throws Exception {
        Auction auction = running();
        service.setAutoBid("AUC-A", a, 1_500_000);
        assertEquals(a, auction.getHighestBidder());
        assertEquals(1_100_000, auction.getCurrentPrice());
    }

    @Test
    void testWinnerPaysSecondMaxPlusStep() throws Exception {
        Auction auction = running();
        service.setAutoBid("AUC-A", a, 1_500_000);
        service.setAutoBid("AUC-A", b, 1_200_000);
        assertEquals(a, auction.getHighestBidder());
        assertEquals(1_300_000, auction.getCurrentPrice());
    }

    @Test
    void testRegistrationOrderDoesNotMatterWhenMaxDiffers() throws Exception {
        Auction auction = running();
        service.setAutoBid("AUC-A", b, 1_200_000);
        service.setAutoBid("AUC-A", a, 1_500_000);
        assertEquals(a, auction.getHighestBidder());
        assertEquals(1_300_000, auction.getCurrentPrice());
    }

    @Test
    void testPriceIsCappedAtWinnerMax() throws Exception {
        Auction auction = running();
        service.setAutoBid("AUC-A", a, 1_500_000);
        service.setAutoBid("AUC-A", b, 1_450_000);
        assertEquals(a, auction.getHighestBidder());
        assertEquals(1_500_000, auction.getCurrentPrice());
    }

    @Test
    void testTieGoesToEarlierRegistrationAtThatMax() throws Exception {
        Auction auction = running();
        service.setAutoBid("AUC-A", a, 1_500_000);
        service.setAutoBid("AUC-A", b, 1_500_000);
        assertEquals(a, auction.getHighestBidder());
        assertEquals(1_500_000, auction.getCurrentPrice());
    }

    @Test
    void testTieOtherWayRound() throws Exception {
        Auction auction = running();
        service.setAutoBid("AUC-A", b, 1_500_000);
        service.setAutoBid("AUC-A", a, 1_500_000);
        assertEquals(b, auction.getHighestBidder());
        assertEquals(1_500_000, auction.getCurrentPrice());
    }

    @Test
    void testManualBidBelowAutoMaxIsAnsweredOneStepHigher() throws Exception {
        Auction auction = running();
        service.setAutoBid("AUC-A", a, 1_500_000);
        service.placeBid("AUC-A", c, 1_200_000);
        assertEquals(a, auction.getHighestBidder());
        assertEquals(1_300_000, auction.getCurrentPrice());
        assertEquals(List.of(1_100_000.0, 1_200_000.0, 1_300_000.0), amounts(auction));
    }

    @Test
    void testManualBidAboveAutoMaxWinsWithoutAnswer() throws Exception {
        Auction auction = running();
        service.setAutoBid("AUC-A", a, 1_500_000);
        service.placeBid("AUC-A", c, 1_600_000);
        assertEquals(c, auction.getHighestBidder());
        assertEquals(1_600_000, auction.getCurrentPrice());
        assertEquals(2, auction.getBids().size());
    }

    @Test
    void testManualBidEqualToAutoMaxLeads() throws Exception {
        Auction auction = running();
        service.setAutoBid("AUC-A", a, 1_500_000);
        service.placeBid("AUC-A", c, 1_500_000);
        assertEquals(c, auction.getHighestBidder());
        assertEquals(1_500_000, auction.getCurrentPrice());
    }

    @Test
    void testLeaderRaisingOwnMaxDoesNotRaiseThePrice() throws Exception {
        Auction auction = running();
        service.setAutoBid("AUC-A", a, 1_500_000);
        service.setAutoBid("AUC-A", a, 1_800_000);
        assertEquals(1, auction.getBids().size());
        assertEquals(1_100_000, auction.getCurrentPrice());
        assertEquals(1, auction.getAutoBids().size());
    }

    @Test
    void testNewRivalAfterLeaderMakesLeaderRaiseOnlyAsNeeded() throws Exception {
        Auction auction = running();
        service.setAutoBid("AUC-A", a, 1_800_000);
        service.setAutoBid("AUC-A", b, 1_250_000);
        assertEquals(a, auction.getHighestBidder());
        assertEquals(1_350_000, auction.getCurrentPrice());
    }

    @Test
    void testRegistrationIsValidated() throws Exception {
        Auction auction = running();
        assertThrows(InvalidBidException.class, () -> service.setAutoBid("AUC-A", a, 1_000_000));
        assertThrows(InvalidBidException.class, () -> service.setAutoBid("AUC-A", a, Double.NaN));
        Bidder poor = new Bidder("B09", "poor", "1234", "p@gmail.com", 1_200_000);
        assertThrows(InvalidBidException.class, () -> service.setAutoBid("AUC-A", poor, 1_500_000));
        assertThrows(AuthenticationException.class, () -> service.setAutoBid("AUC-A", null, 1_500_000));
        b.setActive(false);
        assertThrows(AuthenticationException.class, () -> service.setAutoBid("AUC-A", b, 1_500_000));
        assertEquals(0, auction.getAutoBids().size());
        assertEquals(0, auction.getBids().size());
    }

    @Test
    void testOnlyRunningAndNotExpiredAuctionsAcceptAutoBids() throws Exception {
        var item = ItemCreators.create("ART", "I2", new ItemSpec("Tranh", "", START,
                Map.of("artist", "A", "yearCreated", "2000")));
        service.registerAuction(new Auction("AUC-OPEN", item, seller, STEP, LocalDateTime.now().plusHours(1)));
        assertThrows(AuctionClosedException.class, () -> service.setAutoBid("AUC-OPEN", a, 1_500_000));
        Auction late = running(START, STEP, LocalDateTime.now().minusSeconds(1));
        assertThrows(AuctionClosedException.class, () -> service.setAutoBid("AUC-A", a, 1_500_000));
        assertEquals(AuctionStatus.FINISHED, late.getStatus());
        assertThrows(AuctionClosedException.class, () -> service.setAutoBid("AUC-NONE", a, 1_500_000));
    }

    @Test
    void testCancelStopsFurtherAnswers() throws Exception {
        Auction auction = running();
        service.setAutoBid("AUC-A", a, 1_500_000);
        service.cancelAutoBid("AUC-A", a);
        assertEquals(1_100_000, auction.getCurrentPrice());
        service.placeBid("AUC-A", c, 1_200_000);
        assertEquals(c, auction.getHighestBidder());
        assertThrows(InvalidBidException.class, () -> service.cancelAutoBid("AUC-A", a));
    }

    @Test
    void testBannedAutoBidderIsIgnored() throws Exception {
        Auction auction = running();
        service.setAutoBid("AUC-A", a, 1_500_000);
        a.setActive(false);
        service.placeBid("AUC-A", c, 1_200_000);
        assertEquals(c, auction.getHighestBidder());
        assertEquals(1_200_000, auction.getCurrentPrice());
    }

    @Test
    void testHugeRangeWithStepOneIsInstant() throws Exception {
        Auction auction = running(1, 1, LocalDateTime.now().plusHours(1));
        long begin = System.nanoTime();
        service.setAutoBid("AUC-A", a, 1_000_000_000_000.0);
        service.setAutoBid("AUC-A", b, 999_999_999_995.0);
        long millis = (System.nanoTime() - begin) / 1_000_000;
        assertTrue(millis < 1000, "mat " + millis + " ms");
        assertEquals(a, auction.getHighestBidder());
        assertEquals(999_999_999_996.0, auction.getCurrentPrice());
        assertEquals(2, auction.getBids().size());
    }

    @Test
    void testAutoAnswerIsAnnouncedAfterManualBid() throws Exception {
        running();
        List<String> seen = new ArrayList<>();
        service.addObserver(new AuctionObserver() {
            @Override
            public void onNewBid(String auctionId, String bidderName, double amount) {
                seen.add(bidderName + "@" + (long) amount);
            }

            @Override
            public void onAuctionChanged(Auction changed) {
            }

            @Override
            public void onAuctionDeleted(String auctionId) {
            }
        });
        service.setAutoBid("AUC-A", a, 1_500_000);
        service.placeBid("AUC-A", c, 1_200_000);
        assertEquals(List.of("a@1100000", "c@1200000", "a@1300000"), seen);
    }

    @Test
    void testAutoAnswerInLastMinutesExtendsOnlyOnce() throws Exception {
        LocalDateTime end = LocalDateTime.now().plusSeconds(90);
        Auction auction = running(START, STEP, end);
        service.setAutoBid("AUC-A", a, 1_500_000);
        assertEquals(1, auction.getExtensions());
        service.placeBid("AUC-A", c, 1_200_000);
        assertEquals(1, auction.getExtensions());
        assertEquals(end.plusMinutes(2), auction.getEndTime());
    }

    @Test
    void testAutoBidOutsideWindowDoesNotExtend() throws Exception {
        Auction auction = running();
        service.setAutoBid("AUC-A", a, 1_500_000);
        assertEquals(0, auction.getExtensions());
    }

    @Test
    void testFileWrittenBeforeAutoBidFeatureStillWorks() throws Exception {
        Auction auction = running();
        Field field = Auction.class.getDeclaredField("autoBids");
        field.setAccessible(true);
        field.set(auction, null);
        Auction loaded = roundTrip(auction);
        assertEquals(0, loaded.getAutoBids().size());
        assertNull(loaded.resolveAutoBids());
        loaded.registerAutoBid(a, 1_500_000);
        assertNotNull(loaded.resolveAutoBids());
    }

    @Test
    void testAutoBidsSurviveSerialization() throws Exception {
        Auction auction = running();
        service.setAutoBid("AUC-A", a, 1_800_000);
        Auction loaded = roundTrip(auction);
        loaded.registerAutoBid(b, 1_250_000);
        assertNotNull(loaded.resolveAutoBids());
        assertEquals("a", loaded.getHighestBidder().getUsername());
        assertEquals(1_350_000, loaded.getCurrentPrice());
    }

    @Test
    void testConcurrentManualAndAutoBidsKeepBidsOrdered() throws Exception {
        Auction auction = running();
        List<Bidder> buyers = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            buyers.add(new Bidder("C" + i, "c" + i, "1234", "c@gmail.com", 1e12));
        }
        ExecutorService pool = Executors.newFixedThreadPool(10);
        CountDownLatch go = new CountDownLatch(1);
        for (int i = 0; i < 10; i++) {
            Bidder buyer = buyers.get(i);
            double amount = 1_100_000 + i * 150_000;
            boolean auto = i % 2 == 0;
            pool.submit(() -> {
                go.await();
                try {
                    if (auto) {
                        service.setAutoBid("AUC-A", buyer, amount + 700_000);
                    } else {
                        service.placeBid("AUC-A", buyer, amount);
                    }
                } catch (InvalidBidException late) {
                    // da bi nguoi khac vuot truoc
                }
                return null;
            });
        }
        go.countDown();
        pool.shutdown();
        assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));
        List<Bid> bids = auction.getBids();
        for (int i = 1; i < bids.size(); i++) {
            assertTrue(bids.get(i).getAmount() >= bids.get(i - 1).getAmount() + STEP);
        }
        Bid last = bids.get(bids.size() - 1);
        assertEquals(last.getBidder(), auction.getHighestBidder());
        assertEquals(last.getAmount(), auction.getCurrentPrice());
        auction.getAutoBids().forEach(autoBid -> assertTrue(
                bids.stream().filter(x -> x.getBidder() == autoBid.getBidder())
                        .allMatch(x -> x.getAmount() <= autoBid.getMaxAmount())));
    }

    private static List<Double> amounts(Auction auction) {
        return auction.getBids().stream().map(Bid::getAmount).toList();
    }

    private static Auction roundTrip(Auction auction) throws Exception {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(buffer)) {
            out.writeObject(auction);
        }
        return (Auction) new ObjectInputStream(new ByteArrayInputStream(buffer.toByteArray())).readObject();
    }
}
