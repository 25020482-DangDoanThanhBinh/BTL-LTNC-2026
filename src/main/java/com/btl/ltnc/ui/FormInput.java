package com.btl.ltnc.ui;

/** Doc so nguoi dung go vao bieu mau; khong phu thuoc JavaFX nen test duoc. */
public final class FormInput {
    private static final int MAX_HOURS = 24 * 365;

    private FormInput() {
    }

    /** So tien nguyen; loi thi bao ro ten o nhap. */
    public static double money(String text, String label) {
        try {
            return Formatters.number(text);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(label + " phải là số nguyên, ví dụ 30.000.000");
        }
    }

    /** Thoi luong phai la so nguyen duong, khong tu lam tron 1.5 thanh 1. */
    public static long hours(String text) {
        String value = text == null ? "" : text.trim();
        if (!value.matches("[1-9]\\d*")) {
            throw new IllegalArgumentException("Thời lượng phải là số nguyên dương (giờ)");
        }
        if (value.length() > 4 || Long.parseLong(value) > MAX_HOURS) {
            throw new IllegalArgumentException("Thời lượng tối đa là " + MAX_HOURS + " giờ");
        }
        return Long.parseLong(value);
    }
}
