package com.btl.ltnc.server;

import com.btl.ltnc.client.RemoteGateway;
import com.btl.ltnc.common.AuctionStatus;
import com.btl.ltnc.common.Event;
import com.btl.ltnc.common.ItemSpec;
import com.btl.ltnc.common.exception.RequestFailedException;
import com.btl.ltnc.domain.Auction;
import com.btl.ltnc.domain.Seller;
import com.btl.ltnc.domain.SnipePolicy;
import com.btl.ltnc.storage.DataStorage;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** Cac kich ban nghiem thu tuan 10, chay qua socket that. */
public class Week10ScenarioTest {
    private static final ItemSpec PAINTING =
            new ItemSpec("Tranh", "", 5000, Map.of("artist", "A", "yearCreated", "2000"));

    private static AuctionServer start(Path file) throws IOException {
        AuctionServer server = new AuctionServer(0, new DataStorage(file));
        server.startAsync();
        return server;
    }

    private static RemoteGateway connect(AuctionServer server, String username) throws IOException {
        RemoteGateway gateway = new RemoteGateway("localhost", server.getLocalPort());
        gateway.login(username, "1234");
        return gateway;
    }

    private static int bidTogether(AuctionServer server, String prefix, long base, long step) throws Exception {
        List<RemoteGateway> gateways = new ArrayList<>();
        ExecutorService pool = Executors.newFixedThreadPool(10);
        CountDownLatch go = new CountDownLatch(1);
        try {
            List<Future<Boolean>> results = new ArrayList<>();
            for (int i = 0; i < 10; i++) {
                RemoteGateway gateway = new RemoteGateway("localhost", server.getLocalPort());
                gateways.add(gateway);
                gateway.register(prefix + i, "1234", "a@b.com", "BIDDER", 100_000_000);
                gateway.login(prefix + i, "1234");
                double amount = base + i * step;
                results.add(pool.submit(() -> {
                    go.await();
                    try {
                        gateway.placeBid("AUC-101", amount);
                        return true;
                    } catch (RequestFailedException rejected) {
                        return false;
                    }
                }));
            }
            go.countDown();
            int accepted = 0;
            for (Future<Boolean> result : results) {
                accepted += result.get(10, TimeUnit.SECONDS) ? 1 : 0;
            }
            return accepted;
        } finally {
            pool.shutdownNow();
            gateways.forEach(RemoteGateway::close);
        }
    }

    @Test
    void testTenConcurrentBidsKeepHistoryAfterRestart(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("data.dat");
        AuctionServer server = start(file);
        int accepted;
        try {
            accepted = bidTogether(server, "user", 31_000_000, 1_000_000);
            Auction auction = server.getAuctionService().require("AUC-101");
            assertEquals(accepted, auction.getBids().size());
            assertEquals(40_000_000, auction.getCurrentPrice());
            assertEquals("user9", auction.getHighestBidder().getUsername());
            for (int i = 1; i < auction.getBids().size(); i++) {
                assertTrue(auction.getBids().get(i).getAmount() > auction.getBids().get(i - 1).getAmount());
            }
        } finally {
            server.stop();
        }

        AuctionServer restarted = start(file);
        try {
            Auction loaded = restarted.getAuctionService().require("AUC-101");
            assertEquals(accepted, loaded.getBids().size());
            assertEquals("user9", loaded.getHighestBidder().getUsername());
        } finally {
            restarted.stop();
        }
    }

    @Test
    void testSamePriceOnlyOneWins(@TempDir Path dir) throws Exception {
        AuctionServer server = start(dir.resolve("data.dat"));
        try {
            assertEquals(1, bidTogether(server, "same", 31_000_000, 0));
            assertEquals(1, server.getAuctionService().require("AUC-101").getBids().size());
        } finally {
            server.stop();
        }
    }

    @Test
    void testServerClosesExpiredAuctionAndNotifies(@TempDir Path dir) throws Exception {
        // Phien chi con vai giay nen mac dinh se duoc gia han; test nay kiem tra tu dong dong phien, nen tat gia han.
        AuctionServer server = new AuctionServer(0, new DataStorage(dir.resolve("data.dat")),
                new SnipePolicy(Duration.ZERO, Duration.ofMinutes(1), 0));
        server.startAsync();
        try (RemoteGateway buyer = connect(server, "nguoimua1")) {
            CountDownLatch finished = new CountDownLatch(1);
            Seller seller = (Seller) server.getAuthService().login("nguoiban", "1234");
            Auction auction = server.getAuctionService().createAuction(seller, "ART", PAINTING, 100,
                    LocalDateTime.now().plusSeconds(5));
            server.getAuctionService().startAuction(auction.getAuctionId());
            buyer.onEvent(e -> {
                if (e instanceof Event.AuctionChanged changed
                        && changed.auction().status() == AuctionStatus.FINISHED
                        && "nguoimua1".equals(changed.auction().leader())) {
                    finished.countDown();
                }
            });
            buyer.placeBid(auction.getAuctionId(), 6000);
            assertTrue(finished.await(12, TimeUnit.SECONDS));
            assertThrows(RequestFailedException.class, () -> buyer.placeBid(auction.getAuctionId(), 7000));
        } finally {
            server.stop();
        }
    }

    @Test
    void testPermissionsAreEnforcedByServer(@TempDir Path dir) throws Exception {
        AuctionServer server = start(dir.resolve("data.dat"));
        try (RemoteGateway buyer = connect(server, "nguoimua1");
                RemoteGateway owner = connect(server, "nguoiban");
                RemoteGateway stranger = new RemoteGateway("localhost", server.getLocalPort())) {
            stranger.register("seller2", "1234", "s2@b.com", "SELLER", 0);
            stranger.login("seller2", "1234");
            assertThrows(RequestFailedException.class, () -> buyer.createAuction("ART", PAINTING, 100, 1));
            assertThrows(RequestFailedException.class,
                    () -> stranger.updateAuction("AUC-102", "ART", PAINTING, 100, 0));
            assertThrows(RequestFailedException.class, () -> stranger.deleteAuction("AUC-102", 0));
            assertThrows(RequestFailedException.class, () -> owner.setUserActive("U02", false));
            assertThrows(RequestFailedException.class, () -> owner.placeBid("AUC-101", 31_000_000));
            owner.updateAuction("AUC-102", "ART", PAINTING, 100, 0);
        } finally {
            server.stop();
        }
    }
}
