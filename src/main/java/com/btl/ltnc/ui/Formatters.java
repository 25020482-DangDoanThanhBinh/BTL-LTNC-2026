package com.btl.ltnc.ui;

import com.btl.ltnc.common.AuctionStatus;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAccessor;

/** Dinh dang hien thi. */
public final class Formatters {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm dd/MM");

    private Formatters() {
    }

    public static String money(double amount) {
        return String.format("%,.0f VND", amount);
    }

    public static String time(TemporalAccessor time) {
        return TIME.format(time);
    }

    public static double number(String text) {
        return Double.parseDouble(text.replace(",", "").trim());
    }

    public static String statusStyle(AuctionStatus status) {
        String color = switch (status) {
            case OPEN -> "#1d4ed8";
            case RUNNING -> "#15803d";
            case PAID -> "#7e22ce";
            case CANCELED -> "#dc2626";
            default -> "#475569";
        };
        return "-fx-text-fill: " + color + "; -fx-font-weight: bold;";
    }
}
