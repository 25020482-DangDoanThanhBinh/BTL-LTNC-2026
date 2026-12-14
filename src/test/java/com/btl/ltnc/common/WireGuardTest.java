package com.btl.ltnc.common;

import com.btl.ltnc.server.AuctionServer;
import com.btl.ltnc.storage.DataStorage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.net.Socket;
import java.net.SocketException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** Bo loc deserialization. */
public class WireGuardTest {
    private static byte[] bytes(int copies, Serializable value) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(buffer)) {
            for (int i = 0; i < copies; i++) {
                out.writeObject(value);
                out.reset();
            }
        }
        return buffer.toByteArray();
    }

    private static Request.Call create(String description) {
        ItemSpec spec = new ItemSpec("Tranh", description, 5000, Map.of("artist", "A", "yearCreated", "2000"));
        return new Request.Call(1, new Request.CreateAuction("ART", spec, 100, 2));
    }

    @Test
    void testLongConnectionIsNotCutOff() throws Exception {
        WireGuard guard = WireGuard.forRequests(new ByteArrayInputStream(bytes(5000, create("x".repeat(100)))));
        ObjectInputStream in = guard.open();
        for (int i = 0; i < 5000; i++) {
            assertInstanceOf(Request.Call.class, in.readObject());
            guard.nextMessage();
        }
    }

    @Test
    void testUnknownClassIsRejected() throws Exception {
        ObjectInputStream in = WireGuard.forRequests(
                new ByteArrayInputStream(bytes(1, new HashMap<String, String>()))).open();
        assertThrows(IOException.class, in::readObject);
    }

    @Test
    void testOversizedMessageIsRejected() throws Exception {
        ObjectInputStream in = WireGuard.forRequests(
                new ByteArrayInputStream(bytes(1, create("x".repeat(400_000))))).open();
        assertThrows(IOException.class, in::readObject);
    }

    @Test
    void testServerDropsUnknownObjectAndKeepsRunning(@TempDir Path dir) throws Exception {
        AuctionServer server = new AuctionServer(0, new DataStorage(dir.resolve("data.dat")));
        server.startAsync();
        try (Socket attacker = new Socket("localhost", server.getLocalPort())) {
            attacker.setSoTimeout(5000);
            try {
                ObjectOutputStream out = new ObjectOutputStream(attacker.getOutputStream());
                out.writeObject(new HashMap<String, String>());
                out.flush();
                attacker.getInputStream().readAllBytes(); // tra ve khi server dong ket noi
            } catch (SocketException ignored) {
                // server tu choi ngay khi thay ten lop va dong ket noi, co the truoc khi gui xong:
                // "Broken pipe" hoac "Connection reset" cung la da bi ngat. Qua han 5 giay van la loi.
            }
            try (Socket next = new Socket("localhost", server.getLocalPort())) {
                assertTrue(next.isConnected());
            }
        } finally {
            server.stop();
        }
    }
}
