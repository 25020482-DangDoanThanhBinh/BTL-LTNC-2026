package com.btl.ltnc.storage;

import com.btl.ltnc.common.AuctionStatus;
import com.btl.ltnc.common.ItemSpec;
import com.btl.ltnc.dao.InMemoryAuctionDao;
import com.btl.ltnc.domain.Auction;
import com.btl.ltnc.domain.Bidder;
import com.btl.ltnc.domain.Seller;
import com.btl.ltnc.service.AuctionService;
import java.io.ObjectOutputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** Luu va tai du lieu. */
public class DataStorageTest {
    @Test
    void testSaveAndLoad(@TempDir Path dir) throws Exception {
        DataStorage storage = new DataStorage(dir.resolve("a.dat"));
        assertNull(storage.load());
        AuctionService service = new AuctionService(new InMemoryAuctionDao());
        Seller seller = new Seller("U01", "nguoiban", "1234", "s@gmail.com");
        Bidder bidder = new Bidder("U02", "nguoimua1", "1234", "b@gmail.com", 50_000_000);
        Auction auction = service.createAuction(seller, "ELECTRONICS",
                new ItemSpec("Mac", "", 20_000_000, Map.of("brand", "Apple", "warrantyMonths", "12")),
                500_000, LocalDateTime.now().plusHours(2));
        service.startAuction(auction.getAuctionId());
        service.placeBid(auction.getAuctionId(), bidder, 21_000_000);
        storage.save(new Snapshot(List.of(seller, bidder), service.getAllAuctions()));
        Auction loaded = storage.load().auctions().get(0);
        assertEquals(21_000_000, loaded.getCurrentPrice());
        assertEquals(AuctionStatus.RUNNING, loaded.getStatus());
        assertEquals("nguoimua1", loaded.getHighestBidder().getUsername());
    }

    @Test
    void testUnreadableFileIsBackedUp(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("a.dat");
        Files.writeString(file, "khong phai serialization");
        assertNull(new DataStorage(file).load());
        assertTrue(Files.exists(dir.resolve("a.dat.bak")));
    }

    @Test
    void testEmptyFileCountsAsNoData(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("a.dat");
        Files.createFile(file);
        assertNull(new DataStorage(file).load());
    }
    private static void writeObject(Path file, Object value) throws Exception {
        try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(file))) {
            out.writeObject(value);
        }
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void testClassOutsideAllowListIsRejected(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("a.dat");
        // Snapshot hop le nhung chua mot lop la; neu khong co bo loc thi van doc duoc vi kieu bi xoa luc chay
        writeObject(file, new Snapshot((List) List.of(URI.create("http://example.com")), List.of()));
        assertNull(new DataStorage(file).load());
        assertTrue(Files.exists(dir.resolve("a.dat.bak")));
        assertFalse(Files.exists(file));
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void testOversizedArrayIsRejected(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("a.dat");
        writeObject(file, new Snapshot((List) List.of(new int[1_500_000]), List.of()));
        assertNull(new DataStorage(file).load());
        assertTrue(Files.exists(dir.resolve("a.dat.bak")));
    }

    @Test
    void testEmptySnapshotStillLoads(@TempDir Path dir) throws Exception {
        DataStorage storage = new DataStorage(dir.resolve("a.dat"));
        storage.save(new Snapshot(List.of(), List.of()));
        Snapshot loaded = storage.load();
        assertNotNull(loaded);
        assertTrue(loaded.auctions().isEmpty());
        assertFalse(Files.exists(dir.resolve("a.dat.bak")));
    }
}
