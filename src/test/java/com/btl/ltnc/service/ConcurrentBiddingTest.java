package com.btl.ltnc.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.btl.ltnc.common.AuctionStatus;
import com.btl.ltnc.common.ItemSpec;
import com.btl.ltnc.common.exception.AuctionClosedException;
import com.btl.ltnc.common.exception.InvalidBidException;
import com.btl.ltnc.dao.InMemoryAuctionDao;
import com.btl.ltnc.domain.Auction;
import com.btl.ltnc.domain.Bid;
import com.btl.ltnc.domain.Bidder;
import com.btl.ltnc.domain.Seller;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Timeout;

/**
 * Kiem thu dat gia dong thoi tren AuctionService.
 *
 * <p>Moi test tha N luong cung luc bang CountDownLatch (cong xuat phat), roi dem chinh xac so lan
 * thanh cong va so lan bi tu choi. Neu khoa ReentrantLock cua phien bi bo, cac test nay se bat
 * duoc lost update (hai luong cung doc mot gia, cung ghi) va bao loi.
 */
@Timeout(value = 10, unit = TimeUnit.SECONDS)
class ConcurrentBiddingTest {
    private static final double START_PRICE = 1_000_000;
    private static final double INCREMENT = 100_000;
    private static final int THREADS = 50;
    /** Tao mot lan: constructor User bam mat khau PBKDF2 nen kha cham. So du khong bi tru nen dung lai duoc. */
    private static final List<Bidder> BIDDERS = createBidders(THREADS);

    private AuctionService service;
    private Seller seller;
    private Auction auction;
    private ExecutorService pool;
    private final AtomicInteger bidEvents = new AtomicInteger();

    @BeforeEach
    void setUp() throws Exception {
        service = new AuctionService(new InMemoryAuctionDao());
        seller = new Seller("S1", "seller", "1234", "s@gmail.com");
        auction = service.createAuction(seller, "ELECTRONICS",
                new ItemSpec("Laptop", "", START_PRICE, Map.of("brand", "Dell", "warrantyMonths", "12")),
                INCREMENT, LocalDateTime.now().plusHours(1));
        service.addObserver(new AuctionObserver() {
            @Override
            public void onNewBid(String auctionId, String bidderName, double amount) {
                bidEvents.incrementAndGet();
            }

            @Override
            public void onAuctionChanged(Auction changed) {
            }

            @Override
            public void onAuctionDeleted(String auctionId) {
            }
        });
        service.startAuction(auction.getAuctionId());
        pool = Executors.newFixedThreadPool(THREADS + 1);
    }

    @AfterEach
    void tearDown() {
        pool.shutdownNow();
    }

    /**
     * 50 nguoi cung dat dung muc gia toi thieu. Chi mot nguoi duoc chap nhan; 49 nguoi con lai phai
     * nhan InvalidBidException vi luc ho vao khoa, gia hien tai da tang. Day la ca lost update kinh dien.
     */
    @RepeatedTest(10)
    void testEqualConcurrentBidsHaveExactlyOneWinner() throws Exception {
        double amount = START_PRICE + INCREMENT;
        Outcome outcome = race(THREADS, i -> amount);

        assertEquals(1, outcome.accepted.get(), "chi mot luong duoc dat gia");
        assertEquals(THREADS - 1, outcome.invalid.get(), "cac luong con lai bi tu choi");
        assertEquals(0, outcome.unexpected.get(), "khong co loi la");
        assertEquals(1, auction.getBids().size(), "khong co bid nao bi ghi trung");
        assertEquals(amount, auction.getCurrentPrice());
        assertEquals(1, bidEvents.get(), "Observer chi nhan mot thong bao");
    }

    /**
     * 50 nguoi dat 50 muc gia khac nhau theo thu tu ngau nhien. So bid duoc ghi phai bang so lan thanh
     * cong, moi bid sau cao hon bid truoc it nhat mot buoc gia, va gia cuoi la muc cao nhat.
     */
    @RepeatedTest(10)
    void testDistinctConcurrentBidsKeepPriceLadderConsistent() throws Exception {
        Outcome outcome = race(THREADS, i -> START_PRICE + INCREMENT * (i + 1));

        assertEquals(THREADS, outcome.accepted.get() + outcome.invalid.get());
        assertEquals(0, outcome.unexpected.get());
        List<Bid> bids = auction.getBids();
        assertEquals(outcome.accepted.get(), bids.size(), "moi lan thanh cong ghi dung mot bid");
        assertEquals(outcome.accepted.get(), bidEvents.get());
        for (int i = 1; i < bids.size(); i++) {
            assertTrue(bids.get(i).getAmount() >= bids.get(i - 1).getAmount() + INCREMENT,
                    "bid sau phai cao hon bid truoc it nhat mot buoc gia");
        }
        assertEquals(START_PRICE + INCREMENT * THREADS, auction.getCurrentPrice());
        assertEquals("bidder" + (THREADS - 1), auction.getHighestBidder().getUsername());
    }

    /**
     * Nguoi ban bam ket thuc trong luc nhieu nguoi dang dat gia. Bid nao lot vao truoc khi dong
     * deu duoc ghi; bid den sau bi AuctionClosedException. Nguoi thang la chu cua bid cuoi cung.
     */
    @RepeatedTest(10)
    void testBidsRacingWithFinishNeverLandAfterClose() throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger accepted = new AtomicInteger();
        AtomicInteger closed = new AtomicInteger();
        AtomicInteger invalid = new AtomicInteger();
        AtomicInteger unexpected = new AtomicInteger();
        List<Bidder> bidders = BIDDERS;
        CountDownLatch done = new CountDownLatch(THREADS + 1);
        for (int i = 0; i < THREADS; i++) {
            Bidder bidder = bidders.get(i);
            double amount = START_PRICE + INCREMENT * (i + 1);
            pool.submit(() -> {
                try {
                    start.await();
                    service.placeBid(auction.getAuctionId(), bidder, amount);
                    accepted.incrementAndGet();
                } catch (AuctionClosedException e) {
                    closed.incrementAndGet();
                } catch (InvalidBidException e) {
                    invalid.incrementAndGet(); // thap hon gia hien tai luc vao khoa
                } catch (Exception e) {
                    unexpected.incrementAndGet();
                } finally {
                    done.countDown();
                }
            });
        }
        pool.submit(() -> {
            try {
                start.await();
                service.finishAuction(auction.getAuctionId());
            } catch (Exception e) {
                unexpected.incrementAndGet();
            } finally {
                done.countDown();
            }
        });
        start.countDown();
        assertTrue(done.await(5, TimeUnit.SECONDS), "khong luong nao bi treo");

        assertEquals(0, unexpected.get());
        assertEquals(THREADS, accepted.get() + invalid.get() + closed.get(), "moi luong co dung mot ket qua");
        assertEquals(AuctionStatus.FINISHED, auction.getStatus());
        List<Bid> bids = auction.getBids();
        assertEquals(accepted.get(), bids.size(), "chi bid thanh cong moi duoc ghi");
        if (!bids.isEmpty()) {
            Bid last = bids.get(bids.size() - 1);
            assertEquals(last.getAmount(), auction.getCurrentPrice());
            assertEquals(last.getBidder().getUsername(), auction.getHighestBidder().getUsername());
        }
        int before = bids.size();
        assertThrows(AuctionClosedException.class,
                () -> service.placeBid(auction.getAuctionId(), bidders.get(0), START_PRICE * 100));
        assertEquals(before, auction.getBids().size(), "sau khi dong khong them duoc bid");
    }

    private Outcome race(int threads, AmountFor amountFor) throws InterruptedException {
        List<Bidder> bidders = BIDDERS.subList(0, threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        Outcome outcome = new Outcome();
        for (int i = 0; i < threads; i++) {
            Bidder bidder = bidders.get(i);
            double amount = amountFor.amount(i);
            pool.submit(() -> {
                ready.countDown();
                try {
                    start.await();
                    service.placeBid(auction.getAuctionId(), bidder, amount);
                    outcome.accepted.incrementAndGet();
                } catch (InvalidBidException e) {
                    outcome.invalid.incrementAndGet();
                } catch (Exception e) {
                    outcome.unexpected.incrementAndGet();
                } finally {
                    done.countDown();
                }
            });
        }
        ready.await();
        start.countDown();
        assertTrue(done.await(5, TimeUnit.SECONDS), "khong luong nao bi treo");
        return outcome;
    }

    private static List<Bidder> createBidders(int count) {
        List<Bidder> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            list.add(new Bidder("B" + i, "bidder" + i, "1234", "b" + i + "@gmail.com", 1_000_000_000));
        }
        return list;
    }

    /** Muc gia cua luong thu i. */
    private interface AmountFor {
        double amount(int index);
    }

    /** Ket qua dem duoc sau mot lan cho cac luong dua nhau. */
    private static final class Outcome {
        private final AtomicInteger accepted = new AtomicInteger();
        private final AtomicInteger invalid = new AtomicInteger();
        private final AtomicInteger unexpected = new AtomicInteger();
    }
}
