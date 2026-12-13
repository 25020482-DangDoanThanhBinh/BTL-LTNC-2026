package com.btl.ltnc.server;

import com.btl.ltnc.client.RemoteGateway;
import com.btl.ltnc.common.AuctionDto;
import com.btl.ltnc.common.AuctionStatus;
import com.btl.ltnc.common.Event;
import com.btl.ltnc.common.ItemSpec;
import com.btl.ltnc.common.exception.RequestFailedException;
import com.btl.ltnc.storage.DataStorage;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** Chay server that va nhieu client. */
public class SocketIntegrationTest {
    @Test
    void testBidPermissionLifecycleAndPersistence(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("server.dat");
        AuctionServer server = new AuctionServer(0, new DataStorage(file));
        server.startAsync();
        try (RemoteGateway buyer = new RemoteGateway("localhost", server.getLocalPort());
                RemoteGateway other = new RemoteGateway("localhost", server.getLocalPort());
                RemoteGateway seller = new RemoteGateway("localhost", server.getLocalPort());
                RemoteGateway admin = new RemoteGateway("localhost", server.getLocalPort())) {
            assertThrows(RequestFailedException.class, () -> buyer.placeBid("AUC-101", 31_000_000));
            assertThrows(RequestFailedException.class, () -> buyer.login("nguoimua1", "sai"));
            buyer.login("nguoimua1", "1234");
            other.login("nguoimua2", "1234");
            seller.login("nguoiban", "1234");
            admin.login("admin", "1234");
            CountDownLatch seen = new CountDownLatch(1);
            other.onEvent(e -> {
                if (e instanceof Event.BidPlaced bid && bid.amount() == 31_000_000) {
                    seen.countDown();
                }
            });
            buyer.placeBid("AUC-101", 31_000_000);
            assertTrue(seen.await(5, TimeUnit.SECONDS));
            assertThrows(RequestFailedException.class, () -> buyer.placeBid("AUC-101", 31_100_000));
            assertThrows(RequestFailedException.class,
                    () -> buyer.changeStatus("AUC-101", AuctionStatus.RUNNING, AuctionStatus.CANCELED));

            seller.createAuction("ART", new ItemSpec("Tranh", "", 5000, Map.of("artist", "A", "yearCreated", "2000")),
                    100, 3);
            assertEquals(3, seller.listAuctions().size());
            seller.updateAuction("AUC-103", "ART",
                    new ItemSpec("Tranh moi", "", 6000, Map.of("artist", "A", "yearCreated", "2000")), 100, 0);
            seller.deleteAuction("AUC-103", 1);
            seller.changeStatus("AUC-101", AuctionStatus.RUNNING, AuctionStatus.FINISHED);
            seller.changeStatus("AUC-101", AuctionStatus.FINISHED, AuctionStatus.PAID);

            assertThrows(RequestFailedException.class, () -> seller.listUsers());
            assertEquals(4, admin.listUsers().size());
            admin.setUserActive("U03", false);
            assertThrows(RequestFailedException.class, () -> other.listAuctions());
        } finally {
            server.stop();
        }
        AuctionServer restarted = new AuctionServer(0, new DataStorage(file));
        try {
            assertEquals(AuctionStatus.PAID, restarted.getAuctionService().require("AUC-101").getStatus());
            assertEquals(2, restarted.getAuctionService().getAllAuctions().size());
        } finally {
            restarted.stop();
        }
    }

    @Test
    void testDtoNeverCarriesPassword() {
        List<String> names = Arrays.stream(AuctionDto.class.getRecordComponents()).map(c -> c.getName()).toList();
        assertFalse(names.contains("password"));
        assertFalse(names.contains("seller"));
    }
}
