package com.btl.ltnc.ui;

import com.btl.ltnc.common.AuctionStatus;
import java.time.Duration;

/** Cac quy tac hien thi khong phu thuoc JavaFX nen test duoc. */
public final class Hints {
    private Hints() {
    }

    /** Ly do nut Dat gia bi mo; null nghia la dat duoc. status null nghia la chua chon phien. */
    public static String bidBlocked(AuctionStatus status, String role, boolean sending, boolean offline) {
        if (offline) {
            return "Mất kết nối đến máy chủ. Vui lòng đăng nhập lại.";
        }
        if (status == null) {
            return "Hãy chọn một phiên để xem chi tiết";
        }
        if (!"BIDDER".equals(role)) {
            return "Chỉ Người mua mới đặt giá được";
        }
        return switch (status) {
            case OPEN -> "Phiên chưa bắt đầu";
            case FINISHED, PAID -> "Phiên đã kết thúc";
            case CANCELED -> "Phiên đã bị hủy";
            default -> sending ? "Đang xử lý…" : null;
        };
    }

    /** Giai thich cac nut bat/tat o man quan ly san pham. */
    public static String manage(AuctionStatus status, boolean hasLeader) {
        if (status == null) {
            return "Chọn một phiên trong bảng để sửa, xóa hoặc đổi trạng thái.";
        }
        return switch (status) {
            case OPEN -> "Chờ bắt đầu: được sửa, xóa, bắt đầu hoặc hủy. Chạy rồi mới kết thúc, thanh toán được.";
            case RUNNING -> "Đang diễn ra: chỉ được kết thúc hoặc hủy.";
            case FINISHED -> hasLeader ? "Đã kết thúc: chỉ còn xác nhận thanh toán."
                    : "Đã kết thúc, không có người đặt giá nên không thanh toán được.";
            case PAID -> "Đã thanh toán: không còn thao tác nào.";
            default -> "Đã hủy: không còn thao tác nào.";
        };
    }

    /** O so tien con nguyen goi y cu (hoac trong) thi duoc phep dien lai. */
    public static boolean untouched(String typed, String previousSuggestion) {
        return typed == null || typed.isBlank() || typed.trim().equals(previousSuggestion);
    }

    /** Dong trang thai dau gia tu dong; chuoi rong neu nguoi dung chua bat trong lan dang nhap nay. */
    public static String autoStatus(boolean known, boolean running, boolean leading, boolean maxReached,
            String max) {
        if (!known) {
            return "";
        }
        if (!running) {
            return "Phiên không còn diễn ra nên lệnh tự động đã hết tác dụng.";
        }
        if (maxReached) {
            return "Mức tối đa " + max + " đã bị vượt. Hãy tăng mức tối đa hoặc đặt giá thủ công.";
        }
        return "Đang bật tự động, tối đa " + max + (leading ? ". Bạn đang dẫn đầu." : ".");
    }

    /** Viec can lam voi form khi server gui ban moi cua phien dang chon. */
    public enum FormAction { KEEP, LOAD, CONFLICT }

    public static FormAction formAction(boolean sameAuction, boolean sameRevision, boolean dirty, boolean sending) {
        if (!sameAuction) {
            return FormAction.LOAD;
        }
        if (sameRevision || sending) {
            return FormAction.KEEP;
        }
        return dirty ? FormAction.CONFLICT : FormAction.LOAD;
    }

    public static String countdown(Duration left) {
        if (left.isZero() || left.isNegative()) {
            return "Đã hết giờ, đang chốt phiên…";
        }
        long seconds = (left.toMillis() + 999) / 1000;
        long hours = seconds / 3600;
        long minutes = seconds % 3600 / 60;
        String text = "Còn ";
        if (hours > 0) {
            text += hours + " giờ ";
        }
        if (hours > 0 || minutes > 0) {
            text += minutes + " phút ";
        }
        return text + seconds % 60 + " giây";
    }
}
