package com.btl.ltnc.client;

import com.btl.ltnc.common.Event;
import com.btl.ltnc.common.Request;
import com.btl.ltnc.common.Response;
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
    private final Socket socket = new Socket();
    private final ObjectOutputStream out;
    private final AtomicLong ids = new AtomicLong();
    private final Map<Long, CompletableFuture<Response>> pending = new ConcurrentHashMap<>();
    private volatile Consumer<Event> listener = event -> { };

    public AuctionClient(String host, int port) throws IOException {
        socket.connect(new InetSocketAddress(host, port), 1500);
        out = new ObjectOutputStream(socket.getOutputStream());
        out.flush();
        ObjectInputStream in = new ObjectInputStream(socket.getInputStream());
        Thread reader = new Thread(() -> readLoop(in));
        reader.setDaemon(true);
        reader.start();
    }

    public void onEvent(Consumer<Event> consumer) {
        this.listener = consumer;
    }

    public boolean isConnected() {
        return !socket.isClosed();
    }

    private void readLoop(ObjectInputStream in) {
        try {
            while (true) {
                Object message = in.readObject();
                if (message instanceof Response response) {
                    CompletableFuture<Response> future = pending.remove(response.requestId());
                    if (future != null) {
                        future.complete(response);
                    }
                } else if (message instanceof Event event) {
                    listener.accept(event);
                }
            }
        } catch (IOException | ClassNotFoundException ex) {
            close();
        }
    }

    public Serializable send(Request request) throws IOException {
        long id = ids.incrementAndGet();
        CompletableFuture<Response> future = new CompletableFuture<>();
        pending.put(id, future);
        try {
            synchronized (out) {
                out.writeObject(new Request.Call(id, request));
                out.reset();
                out.flush();
            }
            Response response = future.get(5, TimeUnit.SECONDS);
            if (response.error() != null) {
                throw new RequestFailedException(response.error());
            }
            return response.data();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IOException("Bị gián đoạn", ex);
        } catch (ExecutionException | TimeoutException ex) {
            throw new IOException("Không nhận được phản hồi từ máy chủ", ex);
        } finally {
            pending.remove(id);
        }
    }

    @Override
    public void close() {
        try {
            socket.close();
        } catch (IOException ignored) {
            // socket da dong
        }
        pending.values().forEach(f -> f.completeExceptionally(new IOException("Mất kết nối đến máy chủ")));
    }
}
