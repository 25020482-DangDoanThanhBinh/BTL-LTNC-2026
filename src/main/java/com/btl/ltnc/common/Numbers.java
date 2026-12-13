package com.btl.ltnc.common;

import java.util.regex.Pattern;

/** Mot quy tac doc so dung chung cho giao dien va server. */
public final class Numbers {
    private static final Pattern PLAIN = Pattern.compile("\\d+");
    private static final Pattern GROUPED = Pattern.compile("\\d{1,3}([.,])\\d{3}(\\1\\d{3})*");

    private Numbers() {
    }

    /** Nhan 30000000, 30.000.000 hoac 30,000,000. Khong nhan so am, so thap phan hay chu. */
    public static double parseWhole(String text) {
        String value = text == null ? "" : text.trim();
        if (PLAIN.matcher(value).matches()) {
            return Double.parseDouble(value);
        }
        if (GROUPED.matcher(value).matches()) {
            return Double.parseDouble(value.replaceAll("[.,]", ""));
        }
        throw new NumberFormatException("Số không hợp lệ: " + value);
    }
}
