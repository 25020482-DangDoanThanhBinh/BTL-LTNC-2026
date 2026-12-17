package com.btl.ltnc.factory;

import com.btl.ltnc.common.ItemSpec;
import com.btl.ltnc.common.Numbers;
import com.btl.ltnc.domain.Item;

/** Factory Method: moi loai san pham co mot creator. */
public interface ItemCreator {
    Item create(String itemId, ItemSpec spec);

    static String attr(ItemSpec spec, String key) {
        String value = spec.attrs().get(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập đầy đủ thông tin sản phẩm");
        }
        return value.trim();
    }

    /** Doc so nguyen trong khoang [min, max]; ngoai khoang thi bao loi co ghi ro khoang hop le. */
    static int wholeAttr(ItemSpec spec, String key, String label, int min, int max) {
        String value = attr(spec, key);
        int number;
        try {
            number = Math.toIntExact((long) Numbers.parseWhole(value));
        } catch (NumberFormatException | ArithmeticException ex) {
            throw new IllegalArgumentException(label + " phải là số nguyên không âm, ví dụ 12000 hoặc 12.000");
        }
        if (number < min || number > max) {
            throw new IllegalArgumentException(label + " phải từ " + show(min) + " đến " + show(max));
        }
        return number;
    }

    /** Nam va so nho viet nguyen (2026); so lon thi nhom nghin theo kieu Viet (2.000.000). */
    private static String show(int number) {
        return number > 9999 ? String.format(java.util.Locale.forLanguageTag("vi-VN"), "%,d", number)
                : String.valueOf(number);
    }
}
