package com.btl.ltnc.factory;

import com.btl.ltnc.common.ItemSpec;
import com.btl.ltnc.domain.Electronics;
import com.btl.ltnc.domain.Item;

/** Tao Electronics. */
public class ElectronicsCreator implements ItemCreator {
    @Override
    public Item create(String itemId, ItemSpec spec) {
        return new Electronics(itemId, spec, ItemCreator.attr(spec, "brand"),
                ItemCreator.wholeAttr(spec, "warrantyMonths", "Số tháng bảo hành", 0, 120));
    }
}
