package com.btl.ltnc.server;

import com.btl.ltnc.client.RemoteGateway;
import com.btl.ltnc.common.AuctionDto;
import com.btl.ltnc.common.Event;
import com.btl.ltnc.common.exception.RequestFailedException;
import com.btl.ltnc.storage.DataStorage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** Dau gia tu dong qua socket that. Phien mau AUC-101: khoi diem 30.000.000, buoc gia 500.000, dang chay. */
public class AutoBidSocketTest {
    private static AuctionServer start(Path dir) throws IOException {
        AuctionServer server = new AuctionServer(0, new DataStorage(dir.resolve("data.dat")));
        server.startAsync();
        return server;
    }

    private static RemoteGateway connect(AuctionServer server, String username) throws IOException {
        RemoteGateway gateway = new RemoteGateway("localhost", server.getLocalPort());
        gateway.login(username, "1234");
        return gateway;
    }

    private static AuctionDto first(RemoteGateway gateway) throws IOException {
        return gateway.listAuctions().stream().filter(a -> a.id().equals("AUC-101")).findFirst().orElseThrow();
    }

    @Test
    void testAutoAnswerReachesEveryClientInOrder(@TempDir Path dir) throws Exception {
        AuctionServer server = start(dir);
        try (RemoteGateway auto = connect(server, "nguoimua1");
                RemoteGateway manual = connect(server, "nguoimua2");
                RemoteGateway watcher = new RemoteGateway("localhost", server.getLocalPort())) {
            watcher.register("xem1", "1234", "x@b.com", "BIDDER", 1_000_000);
            watcher.login("xem1", "1234");
            List<String> seen = new CopyOnWriteArrayList<>();
            CountDownLatch three = new CountDownLatch(3);
            watcher.onEvent(e -> {
                if (e instanceof Event.BidPlaced bid) {
                    seen.add(bid.bidder() + "@" + (long) bid.amount());
                    three.countDown();
                }
            });
            auto.setAutoBid("AUC-101", 40_000_000);
            manual.placeBid("AUC-101", 31_000_000);
            assertTrue(three.await(5, TimeUnit.SECONDS));
            assertEquals(List.of("nguoimua1@30500000", "nguoimua2@31000000", "nguoimua1@31500000"), seen);
            assertEquals("nguoimua1", first(manual).leader());
            assertEquals(31_500_000, first(manual).currentPrice());
        } finally {
            server.stop();
        }
    }

    @Test
    void testOnlyBiddersAndValidAmountsAreAccepted(@TempDir Path dir) throws Exception {
        AuctionServer server = start(dir);
        try (RemoteGateway seller = connect(server, "nguoiban");
                RemoteGateway admin = connect(server, "admin");
                RemoteGateway buyer = connect(server, "nguoimua1")) {
            assertEquals("Chỉ người mua mới được bật đấu giá tự động",
                    assertThrows(RequestFailedException.class, () -> seller.setAutoBid("AUC-101", 40_000_000))
                            .getMessage());
            assertThrows(RequestFailedException.class, () -> admin.setAutoBid("AUC-101", 40_000_000));
            assertTrue(assertThrows(RequestFailedException.class, () -> buyer.setAutoBid("AUC-101", 30_000_000))
                    .getMessage().startsWith("Giá tối đa phải từ"));
            assertEquals("Giá tối đa vượt quá số dư của bạn",
                    assertThrows(RequestFailedException.class, () -> buyer.setAutoBid("AUC-101", 200_000_000))
                            .getMessage());
            assertThrows(RequestFailedException.class, () -> buyer.setAutoBid("AUC-999", 40_000_000));
            assertEquals("Bạn chưa bật đấu giá tự động cho phiên này",
                    assertThrows(RequestFailedException.class, () -> buyer.cancelAutoBid("AUC-101")).getMessage());
            assertEquals(30_000_000, first(buyer).currentPrice());
        } finally {
            server.stop();
        }
    }

    @Test
    void testAutoBidStillWorksAfterServerRestart(@TempDir Path dir) throws Exception {
        AuctionServer server = start(dir);
        try (RemoteGateway auto = connect(server, "nguoimua1")) {
            auto.setAutoBid("AUC-101", 40_000_000);
        } finally {
            server.stop();
        }
        AuctionServer restarted = start(dir);
        try (RemoteGateway manual = connect(restarted, "nguoimua2")) {
            manual.placeBid("AUC-101", 31_000_000);
            AuctionDto after = first(manual);
            assertEquals("nguoimua1", after.leader());
            assertEquals(31_500_000, after.currentPrice());
        } finally {
            restarted.stop();
        }
    }

    @Test
    void testCancelOverSocketStopsAnswers(@TempDir Path dir) throws Exception {
        AuctionServer server = start(dir);
        try (RemoteGateway auto = connect(server, "nguoimua1");
                RemoteGateway manual = connect(server, "nguoimua2")) {
            auto.setAutoBid("AUC-101", 40_000_000);
            auto.cancelAutoBid("AUC-101");
            manual.placeBid("AUC-101", 31_000_000);
            assertEquals("nguoimua2", first(manual).leader());
            assertEquals(31_000_000, first(manual).currentPrice());
        } finally {
            server.stop();
        }
    }

    @Test
    void testSixBiddersRegisteringTogetherEndWithTheHighestMax(@TempDir Path dir) throws Exception {
        AuctionServer server = start(dir);
        List<RemoteGateway> gateways = new ArrayList<>();
        ExecutorService pool = Executors.newFixedThreadPool(6);
        try {
            CountDownLatch go = new CountDownLatch(1);
            List<Future<?>> done = new ArrayList<>();
            for (int i = 0; i < 6; i++) {
                RemoteGateway gateway = new RemoteGateway("localhost", server.getLocalPort());
                gateways.add(gateway);
                gateway.register("tu" + i, "1234", "t@b.com", "BIDDER", 100_000_000);
                gateway.login("tu" + i, "1234");
                double max = 31_000_000 + i * 1_000_000;
                done.add(pool.submit(() -> {
                    go.await();
                    try {
                        gateway.setAutoBid("AUC-101", max);
                    } catch (RequestFailedException late) {
                        // muc thap bi gia vuot truoc khi kip dang ky
                    }
                    return null;
                }));
            }
            go.countDown();
            for (Future<?> f : done) {
                f.get(10, TimeUnit.SECONDS);
            }
            AuctionDto result = first(gateways.get(0));
            assertEquals("tu5", result.leader());
            assertEquals(35_500_000, result.currentPrice());
        } finally {
            pool.shutdownNow();
            gateways.forEach(RemoteGateway::close);
            server.stop();
        }
    }
}
