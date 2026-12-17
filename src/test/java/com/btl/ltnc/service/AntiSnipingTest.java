package com.btl.ltnc.service;

import com.btl.ltnc.common.AuctionStatus;
import com.btl.ltnc.common.ItemSpec;
import com.btl.ltnc.common.exception.InvalidBidException;
import com.btl.ltnc.dao.InMemoryAuctionDao;
import com.btl.ltnc.domain.Auction;
import com.btl.ltnc.domain.Bidder;
import com.btl.ltnc.domain.Item;
import com.btl.ltnc.domain.Seller;
import com.btl.ltnc.domain.SnipePolicy;
import com.btl.ltnc.factory.ItemCreators;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Anti-sniping: gia den sat gio ket thuc thi phien duoc gia han. */
public class AntiSnipingTest {
    private static final Seller SELLER = new Seller("S01", "seller1", "1234", "s@gmail.com");
    private static final Bidder BUYER = new Bidder("B01", "buyer1", "1234", "b@gmail.com", 1_000_000_000L);

    private static Auction runningAuction(AuctionService service, LocalDateTime endTime) throws Exception {
        Item item = ItemCreators.create("ART", "I1", new ItemSpec("Tranh", "", 1_000_000,
                Map.of("artist", "A", "yearCreated", "2000")));
        Auction auction = new Auction("AUC-T", item, SELLER, 100_000, endTime);
        service.registerAuction(auction);
        service.startAuction("AUC-T");
        return auction;
    }

    @Test
    void testBidOutsideWindowDoesNotExtend() throws Exception {
        AuctionService service = new AuctionService(new InMemoryAuctionDao());
        LocalDateTime end = LocalDateTime.now().plusMinutes(10);
        Auction auction = runningAuction(service, end);
        service.placeBid("AUC-T", BUYER, 1_100_000);
        assertEquals(end, auction.getEndTime());
        assertEquals(0, auction.getExtensions());
    }

    @Test
    void testBidInsideWindowAddsTwoMinutes() throws Exception {
        AuctionService service = new AuctionService(new InMemoryAuctionDao());
        LocalDateTime end = LocalDateTime.now().plusSeconds(90);
        Auction auction = runningAuction(service, end);
        service.placeBid("AUC-T", BUYER, 1_100_000);
        assertEquals(end.plusMinutes(2), auction.getEndTime());
        assertEquals(1, auction.getExtensions());
    }

    @Test
    void testWindowBoundaryIsInclusive() throws Exception {
        AuctionService service = new AuctionService(new InMemoryAuctionDao());
        LocalDateTime end = LocalDateTime.now().plusHours(1);
        Auction auction = runningAuction(service, end);
        SnipePolicy policy = SnipePolicy.DEFAULT;
        assertFalse(auction.extendIfNearEnd(policy, end.minusMinutes(2).minusNanos(1)));
        assertTrue(auction.extendIfNearEnd(policy, end.minusMinutes(2)));
    }

    @Test
    void testSecondBidRightAfterExtensionDoesNotExtendAgain() throws Exception {
        AuctionService service = new AuctionService(new InMemoryAuctionDao());
        LocalDateTime end = LocalDateTime.now().plusSeconds(30);
        Auction auction = runningAuction(service, end);
        service.placeBid("AUC-T", BUYER, 1_100_000);
        service.placeBid("AUC-T", BUYER, 1_200_000);
        assertEquals(end.plusMinutes(2), auction.getEndTime());
        assertEquals(1, auction.getExtensions());
    }

    @Test
    void testAtMostFiveExtensions() throws Exception {
        SnipePolicy wide = new SnipePolicy(Duration.ofMinutes(30), Duration.ofMinutes(1), 5);
        AuctionService service = new AuctionService(new InMemoryAuctionDao(), wide);
        LocalDateTime end = LocalDateTime.now().plusMinutes(10);
        Auction auction = runningAuction(service, end);
        for (int i = 1; i <= 8; i++) {
            service.placeBid("AUC-T", BUYER, 1_000_000 + i * 100_000);
        }
        assertEquals(5, auction.getExtensions());
        assertEquals(end.plusMinutes(5), auction.getEndTime());
        assertEquals(8, auction.getBids().size());
    }

    @Test
    void testRejectedBidNeverExtends() throws Exception {
        AuctionService service = new AuctionService(new InMemoryAuctionDao());
        LocalDateTime end = LocalDateTime.now().plusSeconds(30);
        Auction auction = runningAuction(service, end);
        assertThrows(InvalidBidException.class, () -> service.placeBid("AUC-T", BUYER, 1_000_001));
        assertEquals(end, auction.getEndTime());
        assertEquals(0, auction.getExtensions());
    }

    @Test
    void testExtendedAuctionIsNotClosedAtOldEndTime() throws Exception {
        AuctionService service = new AuctionService(new InMemoryAuctionDao());
        Auction auction = runningAuction(service, LocalDateTime.now().plusSeconds(30));
        service.placeBid("AUC-T", BUYER, 1_100_000);
        service.finishExpired();
        assertEquals(AuctionStatus.RUNNING, auction.getStatus());
        assertFalse(auction.isExpired());
    }

    @Test
    void testObserverIsToldAboutNewEndTime() throws Exception {
        AuctionService service = new AuctionService(new InMemoryAuctionDao());
        List<LocalDateTime> ends = new ArrayList<>();
        service.addObserver(new AuctionObserver() {
            @Override
            public void onNewBid(String auctionId, String bidderName, double amount) {
            }

            @Override
            public void onAuctionChanged(Auction changed) {
                ends.add(changed.getEndTime());
            }

            @Override
            public void onAuctionDeleted(String auctionId) {
            }
        });
        LocalDateTime end = LocalDateTime.now().plusSeconds(30);
        runningAuction(service, end);
        ends.clear();
        service.placeBid("AUC-T", BUYER, 1_100_000);
        assertEquals(List.of(end.plusMinutes(2)), ends);
    }

    @Test
    void testExtensionDoesNotChangeRevision() throws Exception {
        AuctionService service = new AuctionService(new InMemoryAuctionDao());
        Auction auction = runningAuction(service, LocalDateTime.now().plusSeconds(30));
        service.placeBid("AUC-T", BUYER, 1_100_000);
        assertEquals(0, auction.getRevision());
    }

    @Test
    void testConcurrentLateBidsNeverExceedFiveExtensions() throws Exception {
        SnipePolicy wide = new SnipePolicy(Duration.ofMinutes(30), Duration.ofMinutes(1), 5);
        AuctionService service = new AuctionService(new InMemoryAuctionDao(), wide);
        LocalDateTime end = LocalDateTime.now().plusMinutes(10);
        Auction auction = runningAuction(service, end);
        ExecutorService pool = Executors.newFixedThreadPool(12);
        CountDownLatch go = new CountDownLatch(1);
        AtomicInteger accepted = new AtomicInteger();
        for (int i = 1; i <= 12; i++) {
            double amount = 1_000_000 + i * 100_000;
            pool.submit(() -> {
                go.await();
                try {
                    service.placeBid("AUC-T", BUYER, amount);
                    accepted.incrementAndGet();
                } catch (InvalidBidException late) {
                    // gia da bi nguoi khac vuot truoc
                }
                return null;
            });
        }
        go.countDown();
        pool.shutdown();
        assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));
        assertEquals(Math.min(5, accepted.get()), auction.getExtensions());
        assertEquals(end.plusMinutes(auction.getExtensions()), auction.getEndTime());
    }

    @Test
    void testExtendedEndTimeSurvivesSerialization() throws Exception {
        AuctionService service = new AuctionService(new InMemoryAuctionDao());
        Auction auction = runningAuction(service, LocalDateTime.now().plusSeconds(30));
        service.placeBid("AUC-T", BUYER, 1_100_000);
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(buffer)) {
            out.writeObject(auction);
        }
        Auction loaded = (Auction) new ObjectInputStream(new ByteArrayInputStream(buffer.toByteArray())).readObject();
        assertEquals(auction.getEndTime(), loaded.getEndTime());
        assertEquals(1, loaded.getExtensions());
    }
}
