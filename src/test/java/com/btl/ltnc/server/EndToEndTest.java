package com.btl.ltnc.server;

import com.btl.ltnc.client.AuctionClient;
import com.btl.ltnc.client.RemoteGateway;
import com.btl.ltnc.common.AuctionStatus;
import com.btl.ltnc.common.Event;
import com.btl.ltnc.common.ItemSpec;
import com.btl.ltnc.common.exception.RequestFailedException;
import com.btl.ltnc.storage.DataStorage;
import java.io.IOException;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** Kich ban E3, E5 - E10 cua tuan 12 (E1, E2, E4 nam trong Week10ScenarioTest). */
public class EndToEndTest {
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

    private static ItemSpec art(double price) {
        return new ItemSpec("Tranh", "", price, Map.of("artist", "A", "yearCreated", "2000"));
    }

    private static String rejected(Request action) {
        return assertThrows(RequestFailedException.class, action::run).getMessage();
    }

    private interface Request {
        void run() throws Exception;
    }

    @Test
    void testServerShutdownIsReportedInVietnamese(@TempDir Path dir) throws Exception {
        AuctionServer server = start(dir);
        try (RemoteGateway buyer = connect(server, "nguoimua1")) {
            CountDownLatch lost = new CountDownLatch(1);
            buyer.onDisconnect(lost::countDown);
            server.stop();
            assertTrue(lost.await(5, TimeUnit.SECONDS));
            IOException error = assertThrows(IOException.class, buyer::listAuctions);
            assertEquals(AuctionClient.LOST, error.getMessage());
        } finally {
            server.stop();
        }
    }

    @Test
    void testNoServerGivesReadableMessage() throws Exception {
        int port;
        try (ServerSocket free = new ServerSocket(0)) {
            port = free.getLocalPort();
        }
        IOException error = assertThrows(IOException.class, () -> new RemoteGateway("localhost", port));
        assertEquals(AuctionClient.CANNOT_CONNECT, error.getMessage());
    }

    @Test
    void testSameAccountTwiceIsAllowedAndBothGetEvents(@TempDir Path dir) throws Exception {
        AuctionServer server = start(dir);
        try (RemoteGateway first = connect(server, "nguoimua1");
                RemoteGateway second = connect(server, "nguoimua1")) {
            CountDownLatch seen = new CountDownLatch(2);
            first.onEvent(e -> seen.countDown());
            second.onEvent(e -> seen.countDown());
            first.placeBid("AUC-101", 31_000_000);
            assertTrue(seen.await(5, TimeUnit.SECONDS));
        } finally {
            server.stop();
        }
    }

    @Test
    void testBidderCannotUseSellerOrAdminCommands(@TempDir Path dir) throws Exception {
        AuctionServer server = start(dir);
        try (RemoteGateway buyer = connect(server, "nguoimua1")) {
            assertEquals("Chỉ người bán mới được tạo phiên",
                    rejected(() -> buyer.createAuction("ART", art(5000), 100, 1)));
            assertEquals("Bạn không có quyền quản lý phiên này",
                    rejected(() -> buyer.changeStatus("AUC-101", AuctionStatus.RUNNING, AuctionStatus.CANCELED)));
            assertEquals("Chỉ quản trị viên mới có quyền này", rejected(buyer::listUsers));
        } finally {
            server.stop();
        }
    }

    @Test
    void testBadDataGivesSpecificMessage(@TempDir Path dir) throws Exception {
        AuctionServer server = start(dir);
        try (RemoteGateway seller = connect(server, "nguoiban")) {
            assertEquals("Giá khởi điểm phải lớn hơn 0",
                    rejected(() -> seller.createAuction("ART", art(-1), 100, 1)));
            assertEquals("Thời lượng không hợp lệ",
                    rejected(() -> seller.createAuction("ART", art(5000), 100, 0)));
            assertEquals("Tên đăng nhập đã tồn tại",
                    rejected(() -> seller.register("nguoiban", "1234", "a@b.com", "SELLER", 0)));
            assertEquals("Email không hợp lệ",
                    rejected(() -> seller.register("moi", "1234", "bin@email", "SELLER", 0)));
            assertEquals("Tên đăng nhập không được để trống",
                    rejected(() -> seller.register(" ", "1234", "a@b.com", "SELLER", 0)));
        } finally {
            server.stop();
        }
    }

    @Test
    void testLockedWhileLoggedIn(@TempDir Path dir) throws Exception {
        AuctionServer server = start(dir);
        try (RemoteGateway buyer = connect(server, "nguoimua1");
                RemoteGateway admin = connect(server, "admin")) {
            admin.setUserActive("U02", false);
            assertEquals("Tài khoản của bạn đã bị khóa", rejected(() -> buyer.placeBid("AUC-101", 31_000_000)));
            assertEquals("Tài khoản đã bị khóa", rejected(() -> buyer.login("nguoimua1", "1234")));
        } finally {
            server.stop();
        }
    }

    @Test
    void testLockedAccountStopsReceivingEvents(@TempDir Path dir) throws Exception {
        AuctionServer server = start(dir);
        try (RemoteGateway locked = connect(server, "nguoimua1");
                RemoteGateway other = connect(server, "nguoimua2");
                RemoteGateway admin = connect(server, "admin")) {
            admin.setUserActive("U02", false);
            AtomicInteger lockedEvents = new AtomicInteger();
            locked.onEvent(e -> lockedEvents.incrementAndGet());
            CountDownLatch seen = new CountDownLatch(1);
            other.onEvent(e -> seen.countDown());
            other.placeBid("AUC-101", 31_000_000);
            assertTrue(seen.await(5, TimeUnit.SECONDS));
            Thread.sleep(300);
            assertEquals(0, lockedEvents.get());
        } finally {
            server.stop();
        }
    }

    @Test
    void testLogoutStopsEventsForOldAccount(@TempDir Path dir) throws Exception {
        AuctionServer server = start(dir);
        try (RemoteGateway other = connect(server, "nguoimua2")) {
            AtomicInteger oldEvents = new AtomicInteger();
            AtomicInteger oldDisconnects = new AtomicInteger();
            RemoteGateway old = connect(server, "nguoimua1");
            old.onEvent(e -> oldEvents.incrementAndGet());
            old.onDisconnect(oldDisconnects::incrementAndGet);
            old.close();
            CountDownLatch seen = new CountDownLatch(1);
            other.onEvent(e -> seen.countDown());
            other.placeBid("AUC-101", 31_000_000);
            assertTrue(seen.await(5, TimeUnit.SECONDS));
            assertEquals(0, oldEvents.get());
            assertEquals(0, oldDisconnects.get());
        } finally {
            server.stop();
        }
    }

    @Test
    void testSixClientsAllReceiveTheBid(@TempDir Path dir) throws Exception {
        AuctionServer server = start(dir);
        List<RemoteGateway> watchers = new ArrayList<>();
        try (RemoteGateway buyer = connect(server, "nguoimua1")) {
            CountDownLatch seen = new CountDownLatch(6);
            for (int i = 0; i < 6; i++) {
                RemoteGateway watcher = connect(server, "nguoimua2");
                watchers.add(watcher);
                watcher.onEvent(e -> {
                    if (e instanceof Event.BidPlaced) {
                        seen.countDown();
                    }
                });
            }
            buyer.placeBid("AUC-101", 31_000_000);
            assertTrue(seen.await(5, TimeUnit.SECONDS));
        } finally {
            watchers.forEach(RemoteGateway::close);
            server.stop();
        }
    }

    @Test
    void testCorruptDataFileIsBackedUpAndSeeded(@TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve("data.dat"), "hong");
        AuctionServer server = start(dir);
        try {
            assertTrue(Files.exists(dir.resolve("data.dat.bak")));
            assertEquals(2, server.getAuctionService().getAllAuctions().size());
        } finally {
            server.stop();
        }
    }
}
