package com.btl.ltnc.server;

import com.btl.ltnc.dao.AuctionDao;
import com.btl.ltnc.dao.UserDao;
import com.btl.ltnc.storage.DataStorage;
import com.btl.ltnc.storage.Snapshot;
import java.io.IOException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/** Luu du lieu o luong rieng, toi da 2 giay mot lan. */
public class Persistence implements AutoCloseable {
    private final DataStorage storage;
    private final UserDao users;
    private final AuctionDao auctions;
    private final AtomicBoolean dirty = new AtomicBoolean();
    private final ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor();

    public Persistence(DataStorage storage, UserDao users, AuctionDao auctions) {
        this.storage = storage;
        this.users = users;
        this.auctions = auctions;
        timer.scheduleWithFixedDelay(this::flush, 2, 2, TimeUnit.SECONDS);
    }

    public void markDirty() {
        dirty.set(true);
    }

    public synchronized void flush() {
        if (!dirty.getAndSet(false)) {
            return;
        }
        try {
            storage.save(new Snapshot(users.findAll(), auctions.findAll()));
        } catch (IOException ex) {
            dirty.set(true);
            System.err.println("[Server] Lỗi lưu dữ liệu: " + ex.getMessage());
        }
    }

    @Override
    public void close() {
        timer.shutdown();
        flush();
    }
}
