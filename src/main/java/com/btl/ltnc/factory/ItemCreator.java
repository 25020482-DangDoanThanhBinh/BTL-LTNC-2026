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

    static int wholeAttr(ItemSpec spec, String key, String label) {
        String value = attr(spec, key);
        try {
            return Math.toIntExact((long) Numbers.parseWhole(value));
        } catch (NumberFormatException | ArithmeticException ex) {
            throw new IllegalArgumentException(label + " phải là số nguyên không âm, ví dụ 12000 hoặc 12.000");
        }
    }
}
