package com.btl.ltnc.service;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/** Moi giay quet va tu dong dong phien het gio. */
public class AuctionScheduler implements AutoCloseable {
    private final ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor();

    public AuctionScheduler(AuctionService service) {
        timer.scheduleAtFixedRate(() -> {
            try {
                service.finishExpired();
            } catch (RuntimeException ex) {
                System.err.println("[Scheduler] " + ex.getMessage());
            }
        }, 1, 1, TimeUnit.SECONDS);
    }

    @Override
    public void close() {
        timer.shutdownNow();
    }
}
