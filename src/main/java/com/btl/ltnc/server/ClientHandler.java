package com.btl.ltnc.server;

import com.btl.ltnc.common.Request;
import com.btl.ltnc.common.WireGuard;
import com.btl.ltnc.common.exception.AuthenticationException;
import com.btl.ltnc.domain.User;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.net.Socket;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.function.Consumer;

/** Doc va ghi cho mot client. Gui qua hang doi nen client cham khong chan server. */
public class ClientHandler implements Runnable, ClientContext {
    private final Socket socket;
    private final CommandRouter router;
    private final Consumer<ClientHandler> onClose;
    private final BlockingQueue<Serializable> outbox = new LinkedBlockingQueue<>(1000);
    private volatile User user;

    public ClientHandler(Socket socket, CommandRouter router, Consumer<ClientHandler> onClose) {
        this.socket = socket;
        this.router = router;
        this.onClose = onClose;
    }

    @Override
    public void login(User loggedIn) {
        this.user = loggedIn;
    }

    @Override
    public User user() throws AuthenticationException {
        User current = user;
        if (current == null) {
            throw new AuthenticationException("Bạn chưa đăng nhập");
        }
        if (!current.isActive()) {
            throw new AuthenticationException("Tài khoản của bạn đã bị khóa");
        }
        return current;
    }

    /** Chi nhung tai khoan con hoat dong moi nhan su kien; tai khoan bi khoa thi khong. */
    public boolean isLoggedIn() {
        User current = user;
        return current != null && current.isActive();
    }

    public void send(Serializable message) {
        if (!outbox.offer(message)) {
            close();
        }
    }

    @Override
    public void run() {
        Thread writer = null;
        try {
            ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();
            WireGuard guard = WireGuard.forRequests(socket.getInputStream());
            ObjectInputStream in = guard.open();
            writer = new Thread(() -> writeLoop(out));
            writer.setDaemon(true);
            writer.start();
            while (!socket.isClosed()) {
                Object message = in.readObject();
                guard.nextMessage();
                if (message instanceof Request.Call call) {
                    send(router.route(call, this));
                }
            }
        } catch (IOException | ClassNotFoundException | RuntimeException ex) {
            System.out.println("[Server] Một client đã ngắt kết nối");
        } finally {
            if (writer != null) {
                writer.interrupt();
            }
            close();
        }
    }

    private void writeLoop(ObjectOutputStream out) {
        try {
            while (true) {
                out.writeObject(outbox.take());
                out.reset();
                out.flush();
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (IOException ex) {
            close();
        }
    }

    public void close() {
        onClose.accept(this);
        try {
            socket.close();
        } catch (IOException ignored) {
            // socket da dong
        }
    }
}
