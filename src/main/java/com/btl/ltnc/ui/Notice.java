package com.btl.ltnc.ui;

import javafx.scene.control.Label;

/** Thong bao co mau: do la loi, xanh la thanh cong, xam la thong tin. */
public final class Notice {
    private Notice() {
    }

    public static void error(Label label, String message) {
        show(label, message, "#b91c1c");
    }

    public static void success(Label label, String message) {
        show(label, message, "#15803d");
    }

    public static void info(Label label, String message) {
        show(label, message, "#475569");
    }

    private static void show(Label label, String message, String color) {
        label.setStyle("-fx-text-fill: " + color + ";");
        label.setText(message);
    }
}
