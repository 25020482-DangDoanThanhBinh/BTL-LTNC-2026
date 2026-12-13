package com.btl.ltnc.ui;

import com.btl.ltnc.common.AuctionStatus;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAccessor;
import java.util.Locale;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;
import javafx.util.StringConverter;

/** Dinh dang hien thi. Chi doi chu hien thi, gia tri luu va gui qua mang van la ma tieng Anh. */
public final class Formatters {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm dd/MM");
    private static final Locale VIETNAM = Locale.forLanguageTag("vi-VN");
    private static final Pattern PLAIN = Pattern.compile("\\d+");
    private static final Pattern GROUPED = Pattern.compile("\\d{1,3}([.,]\\d{3})+");

    private Formatters() {
    }

    public static String money(double amount) {
        return String.format(VIETNAM, "%,.0f VND", amount);
    }

    public static String time(TemporalAccessor time) {
        return TIME.format(time);
    }

    /** Nhan 30000000, 30.000.000 hoac 30,000,000. Khong nhan so thap phan hay chu. */
    public static double number(String text) {
        String value = text == null ? "" : text.trim();
        if (PLAIN.matcher(value).matches()) {
            return Double.parseDouble(value);
        }
        if (GROUPED.matcher(value).matches()) {
            return Double.parseDouble(value.replaceAll("[.,]", ""));
        }
        throw new NumberFormatException("So khong hop le: " + value);
    }

    /** Ten trang thai phien de hien thi. */
    public static String status(AuctionStatus status) {
        return switch (status) {
            case OPEN -> "Chờ bắt đầu";
            case RUNNING -> "Đang diễn ra";
            case FINISHED -> "Đã kết thúc";
            case PAID -> "Đã thanh toán";
            default -> "Đã hủy";
        };
    }

    /** Ten vai tro de hien thi. */
    public static String role(String role) {
        return switch (role) {
            case "BIDDER" -> "Người mua";
            case "SELLER" -> "Người bán";
            case "ADMIN" -> "Quản trị viên";
            default -> role;
        };
    }

    /** Ten loai san pham de hien thi. */
    public static String category(String category) {
        return switch (category) {
            case "ELECTRONICS" -> "Đồ điện tử";
            case "ART" -> "Nghệ thuật";
            case "VEHICLE" -> "Phương tiện";
            default -> category;
        };
    }

    /** Ten thuoc tinh san pham de hien thi. */
    public static String attribute(String key) {
        return switch (key) {
            case "brand" -> "Thương hiệu";
            case "warrantyMonths" -> "Bảo hành (tháng)";
            case "artist" -> "Họa sĩ";
            case "yearCreated" -> "Năm sáng tác";
            case "manufacturer" -> "Hãng sản xuất";
            case "mileage" -> "Số km đã đi";
            default -> key;
        };
    }

    /** ComboBox hien chu tieng Viet nhung van giu ma goc lam gia tri. */
    public static StringConverter<String> labels(UnaryOperator<String> label) {
        return new StringConverter<>() {
            @Override
            public String toString(String code) {
                return code == null ? "" : label.apply(code);
            }

            @Override
            public String fromString(String text) {
                return text;
            }
        };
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
