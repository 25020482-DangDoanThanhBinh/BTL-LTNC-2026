package com.btl.ltnc.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.btl.ltnc.common.AuctionStatus;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import javafx.util.StringConverter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Kiem thu Formatters: doi ma tieng Anh sang chu tieng Viet de hien thi.
 *
 * <p>Lop nay chi dung StringConverter (javafx-base), khong can mo cua so, nen chay duoc tren CI.
 */
class FormattersTest {

    @Test
    void testMoneyUsesVietnameseGrouping() {
        assertEquals("30.000.000 VND", Formatters.money(30_000_000));
        assertEquals("0", Formatters.amount(0));
        assertEquals("1.500", Formatters.amount(1499.6), "lam tron ve so nguyen");
    }

    @Test
    void testTimeFormat() {
        assertEquals("05/01/2026 09:07", Formatters.time(LocalDateTime.of(2026, 1, 5, 9, 7)));
    }

    @ParameterizedTest
    @CsvSource({"30000000, 30000000", "30.000.000, 30000000", "'30,000,000', 30000000", "' 42 ', 42"})
    void testNumberAcceptsPlainAndGrouped(String text, double expected) {
        assertEquals(expected, Formatters.number(text));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "abc", "1.5", "12,3", "-5"})
    void testNumberRejectsDecimalsAndText(String text) {
        assertThrows(NumberFormatException.class, () -> Formatters.number(text));
    }

    @Test
    void testNumberRejectsNull() {
        assertThrows(NumberFormatException.class, () -> Formatters.number(null));
    }

    @Test
    void testEveryStatusHasItsOwnLabelAndStyle() {
        Set<String> labels = new HashSet<>();
        Set<String> styles = new HashSet<>();
        for (AuctionStatus status : AuctionStatus.values()) {
            labels.add(Formatters.status(status));
            styles.add(Formatters.statusStyle(status));
        }
        assertEquals(AuctionStatus.values().length, labels.size(), "moi trang thai mot nhan rieng");
        assertEquals(AuctionStatus.values().length, styles.size(), "moi trang thai mot mau rieng");
        assertEquals("Đang diễn ra", Formatters.status(AuctionStatus.RUNNING));
        assertEquals("Đã hủy", Formatters.status(AuctionStatus.CANCELED));
    }

    @ParameterizedTest
    @EnumSource(AuctionStatus.class)
    void testStatusStyleIsJavaFxCss(AuctionStatus status) {
        assertTrue(Formatters.statusStyle(status).startsWith("-fx-text-fill: #"));
    }

    @ParameterizedTest
    @CsvSource({"BIDDER, Người mua", "SELLER, Người bán", "ADMIN, Quản trị viên", "GUEST, GUEST"})
    void testRole(String code, String label) {
        assertEquals(label, Formatters.role(code));
    }

    @ParameterizedTest
    @CsvSource({"ELECTRONICS, Đồ điện tử", "ART, Nghệ thuật", "VEHICLE, Phương tiện", "FOOD, FOOD"})
    void testCategory(String code, String label) {
        assertEquals(label, Formatters.category(code));
    }

    @ParameterizedTest
    @CsvSource({"brand, Thương hiệu", "warrantyMonths, Bảo hành (tháng)", "artist, Họa sĩ",
        "yearCreated, Năm sáng tác", "manufacturer, Hãng sản xuất", "mileage, Số km đã đi", "color, color"})
    void testAttribute(String key, String label) {
        assertEquals(label, Formatters.attribute(key));
    }

    @Test
    void testComboBoxConverterShowsLabelButKeepsCode() {
        StringConverter<String> converter = Formatters.labels(Formatters::role);
        assertEquals("Người bán", converter.toString("SELLER"));
        assertEquals("", converter.toString(null));
        assertEquals("SELLER", converter.fromString("SELLER"));
    }
}
