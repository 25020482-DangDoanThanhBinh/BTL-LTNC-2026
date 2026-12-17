package com.btl.ltnc.ui;

import java.io.IOException;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import javafx.application.Platform;

/** Chay thao tac mang o luong nen de giao dien khong bi do. */
public final class Async {
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "gui-network");
        thread.setDaemon(true);
        return thread;
    });

    private Async() {
    }

    private static String describe(Exception ex) {
        if (ex instanceof IOException && ex.getMessage() != null) {
            return ex.getMessage();
        }
        System.err.println("[GUI] Lỗi không mong muốn: " + ex);
        return "Đã xảy ra lỗi không mong muốn. Vui lòng thử lại.";
    }

    /** onSuccess va onError luon chay tren JavaFX Application Thread. */
    public static <T> void run(Callable<T> work, Consumer<T> onSuccess, Consumer<String> onError) {
        WORKER.execute(() -> {
            try {
                T result = work.call();
                Platform.runLater(() -> onSuccess.accept(result));
            } catch (Exception ex) {
                String message = describe(ex);
                Platform.runLater(() -> onError.accept(message));
            }
        });
    }
}
