package com.btl.ltnc.dao;

import com.btl.ltnc.common.ItemSpec;
import com.btl.ltnc.domain.Auction;
import com.btl.ltnc.domain.Seller;
import com.btl.ltnc.factory.ItemCreators;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Luu, tim va xoa phien trong bo nho. */
public class InMemoryAuctionDaoTest {
    private final AuctionDao dao = new InMemoryAuctionDao();
    private final Seller seller = new Seller("U01", "nguoiban", "1234", "s@gmail.com");

    private Auction auction(String id) {
        ItemSpec spec = new ItemSpec("Tranh", "", 1000, Map.of("artist", "A", "yearCreated", "1960"));
        return new Auction(id, ItemCreators.create("ART", "ITEM-" + id, spec), seller, 100,
                LocalDateTime.now().plusHours(1));
    }

    @Test
    void testSaveThenFind() {
        Auction auction = auction("AUC-1");
        dao.save(auction);
        assertSame(auction, dao.findById("AUC-1"));
        assertNull(dao.findById("AUC-2"));
    }

    @Test
    void testSameIdReplacesAndKeepsOrder() {
        Auction first = auction("AUC-1");
        Auction second = auction("AUC-2");
        Auction replacement = auction("AUC-1");
        dao.save(first);
        dao.save(second);
        dao.save(replacement);
        assertEquals(List.of(replacement, second), dao.findAll());
    }

    @Test
    void testDelete() {
        dao.save(auction("AUC-1"));
        dao.delete("AUC-404");
        assertEquals(1, dao.findAll().size());
        dao.delete("AUC-1");
        assertNull(dao.findById("AUC-1"));
        assertTrue(dao.findAll().isEmpty());
    }

    @Test
    void testFindAllReturnsCopy() {
        dao.save(auction("AUC-1"));
        dao.findAll().clear();
        assertEquals(1, dao.findAll().size());
    }
}
