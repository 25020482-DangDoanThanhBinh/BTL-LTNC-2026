package com.btl.ltnc.factory;

import com.btl.ltnc.common.ItemSpec;
import com.btl.ltnc.domain.Vehicle;
import com.btl.ltnc.domain.Item;

/** Tao Vehicle. */
public class VehicleCreator implements ItemCreator {
    @Override
    public Item create(String itemId, ItemSpec spec) {
        return new Vehicle(itemId, spec, ItemCreator.attr(spec, "manufacturer"),
                Double.parseDouble(ItemCreator.attr(spec, "mileage")));
    }
}
