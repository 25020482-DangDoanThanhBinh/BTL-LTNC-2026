package com.btl.ltnc.server;

import com.btl.ltnc.client.RemoteGateway;
import com.btl.ltnc.common.ItemSpec;
import com.btl.ltnc.common.exception.RequestFailedException;
import com.btl.ltnc.storage.DataStorage;
import com.btl.ltnc.ui.Hints;
import java.nio.file.Path;
import java.util.Map;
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
    void testFormNeverReplacedWhileSendingOrDirty() {
        assertEquals(Hints.FormAction.KEEP, Hints.formAction(true, false, false, true));
        assertEquals(Hints.FormAction.CONFLICT, Hints.formAction(true, false, true, false));
        assertEquals(Hints.FormAction.LOAD, Hints.formAction(true, false, false, false));
        assertEquals(Hints.FormAction.KEEP, Hints.formAction(true, true, true, false));
        assertEquals(Hints.FormAction.LOAD, Hints.formAction(false, false, false, false));
    }
}
