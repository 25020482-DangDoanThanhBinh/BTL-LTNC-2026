package com.btl.ltnc.factory;

import com.btl.ltnc.common.ItemSpec;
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
}
