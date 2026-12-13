package com.btl.ltnc.client;

import com.btl.ltnc.common.Event;
import com.btl.ltnc.common.Request;
import com.btl.ltnc.common.Response;
import com.btl.ltnc.common.WireGuard;
import com.btl.ltnc.common.exception.RequestFailedException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

/** Ket noi socket: gui lenh, cho phan hoi, nhan su kien. */
public class AuctionClient implements AutoCloseable {
    /** Cau bao khi khong mo duoc ket noi. */
    public static final String CANNOT_CONNECT =
            "Không thể kết nối đến máy chủ. Hãy chạy máy chủ (AuctionServer) rồi thử lại.";
    /** Cau bao khi dang dung thi mat ket noi. */
    public static final String LOST = "Mất kết nối đến máy chủ. Vui lòng đăng nhập lại.";

    private final Socket socket = new Socket();
    private final ObjectOutputStream out;
    private final AtomicLong ids = new AtomicLong();
    private final Map<Long, CompletableFuture<Response>> pending = new ConcurrentHashMap<>();
    private volatile Consumer<Event> listener = event -> { };
    private volatile Runnable disconnectListener = () -> { };
    private volatile boolean closedByUser;
    private volatile boolean lost;

    public AuctionClient(String host, int port) throws IOException {
        ObjectInputStream in;
        WireGuard guard;
        try {
            socket.connect(new InetSocketAddress(host, port), 1500);
            socket.setSoTimeout(5000);
            out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();
            guard = WireGuard.forReplies(socket.getInputStream());
            in = guard.open();
            socket.setSoTimeout(0);
        } catch (IOException ex) {
            shutdown();
            throw new IOException(CANNOT_CONNECT, ex);
        }
        Thread reader = new Thread(() -> readLoop(in, guard));
        reader.setDaemon(true);
        reader.start();
    }

    /** Goi khi mat ket noi ngoai y muon; goi ngay neu da mat truoc do. */
    public void onDisconnect(Runnable action) {
        this.disconnectListener = action;
        if (lost) {
            action.run();
        }
    }

    public void onEvent(Consumer<Event> consumer) {
        this.listener = consumer;
    }

    public boolean isConnected() {
        return !socket.isClosed();
    }

    private void readLoop(ObjectInputStream in, WireGuard guard) {
        try {
            while (true) {
                Object message = in.readObject();
                guard.nextMessage();
                if (message instanceof Response response) {
                    CompletableFuture<Response> future = pending.remove(response.requestId());
                    if (future != null) {
                        future.complete(response);
                    }
                } else if (message instanceof Event event) {
                    listener.accept(event);
                }
            }
        } catch (IOException | ClassNotFoundException | RuntimeException ex) {
            if (!closedByUser) {
                lost = true;
                shutdown();
                disconnectListener.run();
            }
        }
    }

    public Serializable send(Request request) throws IOException {
        if (socket.isClosed()) {
            throw new IOException(LOST);
        }
        long id = ids.incrementAndGet();
        CompletableFuture<Response> future = new CompletableFuture<>();
        pending.put(id, future);
        try {
            write(new Request.Call(id, request));
            Response response = future.get(5, TimeUnit.SECONDS);
            if (response.error() != null) {
                throw new RequestFailedException(response.error());
            }
            return response.data();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IOException("Thao tác bị gián đoạn", ex);
        } catch (ExecutionException ex) {
            throw new IOException(LOST, ex);
        } catch (TimeoutException ex) {
            throw new IOException("Máy chủ không phản hồi. Vui lòng thử lại.", ex);
        } finally {
            pending.remove(id);
        }
    }

    private void write(Request.Call call) throws IOException {
        synchronized (out) {
            try {
                out.writeObject(call);
                out.reset();
                out.flush();
            } catch (IOException ex) {
                throw new IOException(LOST, ex);
            }
        }
    }

    @Override
    public void close() {
        closedByUser = true;
        shutdown();
    }

    private void shutdown() {
        try {
            socket.close();
        } catch (IOException ignored) {
            // socket da dong
        }
        pending.values().forEach(f -> f.completeExceptionally(new IOException(LOST)));
    }
}
