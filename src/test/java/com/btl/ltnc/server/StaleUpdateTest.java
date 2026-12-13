package com.btl.ltnc.server;

import com.btl.ltnc.client.RemoteGateway;
import com.btl.ltnc.common.AuctionStatus;
import com.btl.ltnc.common.ItemSpec;
import com.btl.ltnc.common.exception.AuctionClosedException;
import com.btl.ltnc.common.exception.RequestFailedException;
import com.btl.ltnc.common.exception.StaleDataException;
import com.btl.ltnc.dao.InMemoryAuctionDao;
import com.btl.ltnc.domain.Auction;
import com.btl.ltnc.domain.Seller;
import com.btl.ltnc.service.AuctionService;
import com.btl.ltnc.storage.DataStorage;
import com.btl.ltnc.ui.Hints;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** Hai noi cung sua mot phien: ban cu khong duoc ghi de ban moi. */
public class StaleUpdateTest {
    private static ItemSpec art(String name, String description) {
        return new ItemSpec(name, description, 5000, Map.of("artist", "A", "yearCreated", "2000"));
    }

    @Test
    void testSecondEditorWithOldRevisionIsRejected(@TempDir Path dir) throws Exception {
        AuctionServer server = new AuctionServer(0, new DataStorage(dir.resolve("data.dat")));
        server.startAsync();
        try (RemoteGateway first = new RemoteGateway("localhost", server.getLocalPort());
                RemoteGateway second = new RemoteGateway("localhost", server.getLocalPort())) {
            first.login("nguoiban", "1234");
            second.login("admin", "1234");
            int revision = first.listAuctions().get(1).revision();
            first.updateAuction("AUC-102", "ART", art("Ten moi", "cu"), 100, revision);
            RequestFailedException error = assertThrows(RequestFailedException.class,
                    () -> second.updateAuction("AUC-102", "ART", art("Ten cu", "moi"), 100, revision));
            assertTrue(error.getMessage().startsWith("Phiên đấu giá đã được người khác cập nhật"));
            assertEquals("Ten moi", second.listAuctions().get(1).spec().name());
            second.updateAuction("AUC-102", "ART", art("Ten moi", "moi"), 100, revision + 1);
        } finally {
            server.stop();
        }
    }

    @Test
    void testDeleteWithOldRevisionIsRejectedAndKeepsNewContent(@TempDir Path dir) throws Exception {
        AuctionServer server = new AuctionServer(0, new DataStorage(dir.resolve("data.dat")));
        server.startAsync();
        try (RemoteGateway editor = new RemoteGateway("localhost", server.getLocalPort());
                RemoteGateway deleter = new RemoteGateway("localhost", server.getLocalPort())) {
            editor.login("nguoiban", "1234");
            deleter.login("admin", "1234");
            int seen = deleter.listAuctions().get(1).revision();
            editor.updateAuction("AUC-102", "ART", art("Ten moi", "moi"), 100, seen);
            RequestFailedException error = assertThrows(RequestFailedException.class,
                    () -> deleter.deleteAuction("AUC-102", seen));
            assertTrue(error.getMessage().startsWith("Phiên đấu giá đã được người khác cập nhật"));
            assertEquals(2, deleter.listAuctions().size());
            assertEquals("Ten moi", deleter.listAuctions().get(1).spec().name());
            deleter.deleteAuction("AUC-102", seen + 1);
            assertEquals(1, deleter.listAuctions().size());
        } finally {
            server.stop();
        }
    }

    private static AuctionService serviceWithOneAuction(Auction[] holder) throws Exception {
        AuctionService service = new AuctionService(new InMemoryAuctionDao());
        holder[0] = service.createAuction(new Seller("S1", "ban", "1234", "s@b.com"), "ART",
                art("Tranh", "cu"), 100, LocalDateTime.now().plusHours(2));
        return service;
    }

    @Test
    void testServiceDeleteChecksRevision() throws Exception {
        Auction[] holder = new Auction[1];
        AuctionService service = serviceWithOneAuction(holder);
        String id = holder[0].getAuctionId();
        service.updateItem(id, "ART", art("Tranh", "moi"), 100, 0);
        assertThrows(StaleDataException.class, () -> service.deleteItem(id, 0));
        assertNotNull(service.require(id));
        service.deleteItem(id, 1);
        assertThrows(AuctionClosedException.class, () -> service.require(id));
    }

    @Test
    void testDeleteRacingWithUpdateNeverLosesTheUpdate() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            for (int round = 0; round < 100; round++) {
                Auction[] holder = new Auction[1];
                AuctionService service = serviceWithOneAuction(holder);
                String id = holder[0].getAuctionId();
                CountDownLatch go = new CountDownLatch(1);
                AtomicInteger succeeded = new AtomicInteger();
                Runnable update = () -> run(go, () -> service.updateItem(id, "ART", art("Tranh", "moi"), 100, 0),
                        succeeded);
                Runnable delete = () -> run(go, () -> service.deleteItem(id, 0), succeeded);
                Future<?> first = pool.submit(update);
                Future<?> second = pool.submit(delete);
                go.countDown();
                first.get(5, TimeUnit.SECONDS);
                second.get(5, TimeUnit.SECONDS);
                // Cung bien the cu (revision 0): chi mot trong hai duoc thanh cong, khong bao gio ca hai
                assertEquals(1, succeeded.get(), "vong " + round);
            }
        } finally {
            pool.shutdownNow();
        }
    }

    private interface Step {
        void run() throws Exception;
    }

    private static void run(CountDownLatch go, Step step, AtomicInteger succeeded) {
        try {
            go.await();
            step.run();
            succeeded.incrementAndGet();
        } catch (Exception expected) {
            // bi tu choi vi phien da doi hoac da bi xoa
        }
    }

    @Test
    void testCancelWithOldStatusIsRejected(@TempDir Path dir) throws Exception {
        AuctionServer server = new AuctionServer(0, new DataStorage(dir.resolve("data.dat")));
        server.startAsync();
        try (RemoteGateway starter = new RemoteGateway("localhost", server.getLocalPort());
                RemoteGateway canceller = new RemoteGateway("localhost", server.getLocalPort())) {
            starter.login("nguoiban", "1234");
            canceller.login("admin", "1234");
            starter.changeStatus("AUC-102", AuctionStatus.OPEN, AuctionStatus.RUNNING);
            // canceller van nhin thay OPEN nen gui huy theo trang thai cu
            RequestFailedException error = assertThrows(RequestFailedException.class,
                    () -> canceller.changeStatus("AUC-102", AuctionStatus.OPEN, AuctionStatus.CANCELED));
            assertTrue(error.getMessage().startsWith("Trạng thái phiên đã được người khác thay đổi"));
            assertEquals(AuctionStatus.RUNNING, canceller.listAuctions().get(1).status());
            canceller.changeStatus("AUC-102", AuctionStatus.RUNNING, AuctionStatus.CANCELED);
            assertEquals(AuctionStatus.CANCELED, canceller.listAuctions().get(1).status());
        } finally {
            server.stop();
        }
    }

    @Test
    void testStartRacingWithCancelAllowsOnlyOne() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            for (int round = 0; round < 100; round++) {
                Auction[] holder = new Auction[1];
                AuctionService service = serviceWithOneAuction(holder);
                String id = holder[0].getAuctionId();
                CountDownLatch go = new CountDownLatch(1);
                AtomicInteger succeeded = new AtomicInteger();
                Future<?> start = pool.submit(() -> run(go, () -> service.changeStatus(id, AuctionStatus.OPEN,
                        AuctionStatus.RUNNING), succeeded));
                Future<?> cancel = pool.submit(() -> run(go, () -> service.changeStatus(id, AuctionStatus.OPEN,
                        AuctionStatus.CANCELED), succeeded));
                go.countDown();
                start.get(5, TimeUnit.SECONDS);
                cancel.get(5, TimeUnit.SECONDS);
                assertEquals(1, succeeded.get(), "vong " + round);
            }
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void testFormNeverReplacedWhileSendingOrDirty() {
        assertEquals(Hints.FormAction.KEEP, Hints.formAction(true, false, false, true));
        assertEquals(Hints.FormAction.CONFLICT, Hints.formAction(true, false, true, false));
        assertEquals(Hints.FormAction.LOAD, Hints.formAction(true, false, false, false));
        assertEquals(Hints.FormAction.KEEP, Hints.formAction(true, true, true, false));
        assertEquals(Hints.FormAction.LOAD, Hints.formAction(false, false, false, false));
    }
}
