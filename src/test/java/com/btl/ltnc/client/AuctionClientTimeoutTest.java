package com.btl.ltnc.client;

import com.btl.ltnc.common.ItemSpec;
import com.btl.ltnc.common.Request;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Qua han cho phan hoi: lenh doc cho thu lai, lenh ghi thi dong ket noi de khong bi lam trung. */
public class AuctionClientTimeoutTest {
    /** May chu gia: chap nhan ket noi, gui tieu de luong roi im lang. */
    private static Thread silentServer(ServerSocket server, CountDownLatch finish) {
        Thread thread = new Thread(() -> {
            try (Socket socket = server.accept()) {
                new ObjectOutputStream(socket.getOutputStream()).flush();
                finish.await();
            } catch (IOException | InterruptedException ignored) {
                // ket thuc test
            }
        });
        thread.setDaemon(true);
        thread.start();
        return thread;
    }

    @Test
    void testReadRequestTimeoutKeepsConnectionButWriteRequestClosesIt() throws Exception {
        CountDownLatch finish = new CountDownLatch(1);
        try (ServerSocket server = new ServerSocket(0)) {
            silentServer(server, finish);
            try (AuctionClient client = new AuctionClient("localhost", server.getLocalPort())) {
                CountDownLatch disconnected = new CountDownLatch(1);
                client.onDisconnect(disconnected::countDown);
                client.setReplyTimeout(300);

                IOException readError = assertThrows(IOException.class, () -> client.send(new Request.ListAuctions()));
                assertTrue(readError.getMessage().contains("Vui lòng thử lại"));
                assertTrue(client.isConnected());

                ItemSpec spec = new ItemSpec("Tranh", "", 1000, Map.of("artist", "A", "yearCreated", "2000"));
                IOException writeError = assertThrows(IOException.class,
                        () -> client.send(new Request.CreateAuction("ART", spec, 100, 2)));
                assertEquals(AuctionClient.NO_REPLY_CLOSED, writeError.getMessage());
                assertFalse(client.isConnected());
                assertTrue(disconnected.await(3, TimeUnit.SECONDS));

                IOException after = assertThrows(IOException.class, () -> client.send(new Request.ListAuctions()));
                assertEquals(AuctionClient.LOST, after.getMessage());
            }
        } finally {
            finish.countDown();
        }
    }
}
