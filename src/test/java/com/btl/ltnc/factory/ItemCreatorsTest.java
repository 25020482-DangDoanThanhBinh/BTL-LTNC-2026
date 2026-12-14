package com.btl.ltnc.factory;

import com.btl.ltnc.common.ItemSpec;
import com.btl.ltnc.domain.Art;
import com.btl.ltnc.domain.Electronics;
import com.btl.ltnc.domain.Item;
import com.btl.ltnc.domain.Vehicle;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
/** Kiem thu Factory Method tao Item va kiem tra thuoc tinh. */
public class ItemCreatorsTest {
    @Test
    void testCreateValidItemsAndPolymorphicBehavior() {
        Item e = ItemCreators.create("ELECTRONICS", "I1",
                new ItemSpec("Laptop", "Dep", 10000000, Map.of("brand", "Dell", "warrantyMonths", "12")));
        Item a = ItemCreators.create("ART", "I2",
                new ItemSpec("Tranh", "Co", 5000000, Map.of("artist", "Hoa Si", "yearCreated", "1980")));
        Item v = ItemCreators.create("VEHICLE", "I3",
                new ItemSpec("Xe May", "Moi", 40000000, Map.of("manufacturer", "Honda", "mileage", "1.200")));
        assertInstanceOf(Electronics.class, e);
        assertInstanceOf(Art.class, a);
        assertInstanceOf(Vehicle.class, v);
        assertEquals("ELECTRONICS", e.getCategory());
        assertEquals("ART", a.getCategory());
        assertEquals("VEHICLE", v.getCategory());
        assertTrue(e.calculateShippingFee() > 50000);
        assertTrue(a.calculateShippingFee() > 100000);
        assertTrue(v.calculateShippingFee() > 500000);
    }
    private static void assertRejected(String type, String key1, String value1, String key2, String value2,
            String message) {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> ItemCreators.create(type, "I9",
                        new ItemSpec("A", "B", 1000, Map.of(key1, value1, key2, value2))));
        assertEquals(message, error.getMessage());
    }

    @Test
    void testDescriptionShownToBuyerOnlyWhenPresent() {
        Item with = ItemCreators.create("ELECTRONICS", "I1",
                new ItemSpec("Laptop", " Máy đẹp 99% ", 1000, Map.of("brand", "Dell", "warrantyMonths", "12")));
        assertTrue(with.getItemDetails().contains("\nMô tả: Máy đẹp 99%"));
        for (String type : new String[] {"ELECTRONICS", "ART", "VEHICLE"}) {
            Map<String, String> attrs = switch (type) {
                case "ELECTRONICS" -> Map.of("brand", "Dell", "warrantyMonths", "12");
                case "ART" -> Map.of("artist", "A", "yearCreated", "1980");
                default -> Map.of("manufacturer", "H", "mileage", "100");
            };
            assertTrue(ItemCreators.create(type, "I2", new ItemSpec("X", "Mô tả riêng", 1000, attrs))
                    .getItemDetails().contains("Mô tả: Mô tả riêng"));
            assertFalse(ItemCreators.create(type, "I3", new ItemSpec("X", "  ", 1000, attrs))
                    .getItemDetails().contains("Mô tả"));
        }
    }

    @Test
    void testDescriptionLengthLimit() {
        Map<String, String> attrs = Map.of("brand", "Dell", "warrantyMonths", "12");
        ItemCreators.create("ELECTRONICS", "I1", new ItemSpec("A", "x".repeat(1000), 1000, attrs));
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> ItemCreators.create("ELECTRONICS", "I2", new ItemSpec("A", "x".repeat(1001), 1000, attrs)));
        assertEquals("Mô tả tối đa 1000 ký tự", error.getMessage());
    }

    @Test
    void testAttributeLimits() {
        int year = java.time.Year.now().getValue();
        assertRejected("ELECTRONICS", "brand", "Dell", "warrantyMonths", "121", "Số tháng bảo hành phải từ 0 đến 120");
        assertRejected("ART", "artist", "A", "yearCreated", "999", "Năm sáng tác phải từ 1000 đến " + year);
        assertRejected("ART", "artist", "A", "yearCreated", String.valueOf(year + 1),
                "Năm sáng tác phải từ 1000 đến " + year);
        assertRejected("VEHICLE", "manufacturer", "Honda", "mileage", "2.000.001",
                "Số km đã đi phải từ 0 đến 2.000.000");
        assertRejected("VEHICLE", "manufacturer", "Honda", "mileage", "abc",
                "Số km đã đi phải là số nguyên không âm, ví dụ 12000 hoặc 12.000");
        ItemCreators.create("ELECTRONICS", "I6",
                new ItemSpec("A", "B", 1000, Map.of("brand", "Dell", "warrantyMonths", "0")));
        ItemCreators.create("ELECTRONICS", "I7",
                new ItemSpec("A", "B", 1000, Map.of("brand", "Dell", "warrantyMonths", "120")));
        ItemCreators.create("ART", "I8", new ItemSpec("A", "B", 1000, Map.of("artist", "A", "yearCreated", "1000")));
        ItemCreators.create("VEHICLE", "I9",
                new ItemSpec("A", "B", 1000, Map.of("manufacturer", "H", "mileage", "2.000.000")));
    }

    @Test
    void testCreateInvalidOrNullTypeThrowsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () ->
                ItemCreators.create(null, "I4", new ItemSpec("A", "B", 1000, Map.of("x", "x", "y", "1"))));
        assertThrows(IllegalArgumentException.class, () ->
                ItemCreators.create("FOOD", "I5", new ItemSpec("A", "B", 1000, Map.of("x", "x", "y", "1"))));
    }
}
