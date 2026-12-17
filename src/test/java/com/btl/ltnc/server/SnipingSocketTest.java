package com.btl.ltnc.server;

import com.btl.ltnc.client.RemoteGateway;
import com.btl.ltnc.common.Event;
import com.btl.ltnc.common.ItemSpec;
import com.btl.ltnc.domain.Auction;
import com.btl.ltnc.domain.Seller;
import com.btl.ltnc.storage.DataStorage;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** Gia han phien duoc day toi client va co the doi bang co demo. */
public class SnipingSocketTest {
    @Test
    void testClientReceivesNewEndTime(@TempDir Path dir) throws Exception {
        AuctionServer server = new AuctionServer(0, new DataStorage(dir.resolve("data.dat")));
        server.startAsync();
        try (RemoteGateway buyer = new RemoteGateway("localhost", server.getLocalPort());
                RemoteGateway watcher = new RemoteGateway("localhost", server.getLocalPort())) {
            buyer.login("nguoimua1", "1234");
            watcher.login("nguoimua2", "1234");
            Seller seller = (Seller) server.getAuthService().login("nguoiban", "1234");
            LocalDateTime end = LocalDateTime.now().plusSeconds(60);
            Auction auction = server.getAuctionService().createAuction(seller, "ART",
                    new ItemSpec("Tranh", "", 5000, Map.of("artist", "A", "yearCreated", "2000")), 100, end);
            server.getAuctionService().startAuction(auction.getAuctionId());
            CountDownLatch seen = new CountDownLatch(1);
            AtomicReference<LocalDateTime> received = new AtomicReference<>();
            watcher.onEvent(e -> {
                if (e instanceof Event.AuctionChanged changed && changed.auction().endTime().isAfter(end)) {
                    received.set(changed.auction().endTime());
                    seen.countDown();
                }
            });
            buyer.placeBid(auction.getAuctionId(), 5100);
            assertTrue(seen.await(5, TimeUnit.SECONDS));
            assertEquals(end.plusMinutes(2), received.get());
        } finally {
            server.stop();
        }
    }

    @Test
    void testDemoFlagCreatesRunningAuction(@TempDir Path dir) throws Exception {
        System.setProperty("auction.demoMinutes", "3");
        AuctionServer server;
        try {
            server = new AuctionServer(0, new DataStorage(dir.resolve("data.dat")));
        } finally {
            System.clearProperty("auction.demoMinutes");
        }
        try {
            Auction demo = server.getAuctionService().require("AUC-103");
            assertEquals("RUNNING", demo.getStatus().name());
            long minutes = java.time.Duration.between(LocalDateTime.now(), demo.getEndTime()).toMinutes();
            assertTrue(minutes >= 2 && minutes <= 3);
        } finally {
            server.stop();
        }
    }

    @Test
    void testNoFlagNoDemoAuction(@TempDir Path dir) throws Exception {
        AuctionServer server = new AuctionServer(0, new DataStorage(dir.resolve("data.dat")));
        try {
            assertEquals(2, server.getAuctionService().getAllAuctions().size());
        } finally {
            server.stop();
        }
    }
}
