package com.btl.ltnc.ui;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Doc so tu bieu mau san pham. */
public class FormInputTest {
    @Test
    void testMoney() {
        assertEquals(30_000_000, FormInput.money("30.000.000", "Giá khởi điểm"));
        for (String bad : new String[] {null, "", "abc", "-5", "1.5"}) {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> FormInput.money(bad, "Bước giá"));
            assertTrue(ex.getMessage().startsWith("Bước giá"));
        }
    }

    @Test
    void testHoursAccepted() {
        assertEquals(1, FormInput.hours("1"));
        assertEquals(3, FormInput.hours(" 3 "));
        assertEquals(8760, FormInput.hours("8760"));
    }

    @Test
    void testHoursRejected() {
        for (String bad : new String[] {null, "", "0", "1.5", "-2", "abc", "8761", "99999999999999999999"}) {
            assertThrows(IllegalArgumentException.class, () -> FormInput.hours(bad), String.valueOf(bad));
        }
    }
}
