package com.btl.ltnc.domain;

import com.btl.ltnc.common.ItemSpec;
import java.util.Map;

/** San pham loai VEHICLE. */
public class Vehicle extends Item {
    private static final long serialVersionUID = 1L;
    private final String manufacturer;
    private final double mileage;

    public Vehicle(String itemId, ItemSpec spec, String manufacturer, double mileage) {
        super(itemId, spec);
        this.manufacturer = manufacturer;
        this.mileage = mileage;
    }

    @Override
    public String getCategory() {
        return "VEHICLE";
    }

    @Override
    public Map<String, String> attributes() {
        return Map.of("manufacturer", String.valueOf(manufacturer), "mileage", kilometres());
    }

    @Override
    public String getItemDetails() {
        return "Loại sản phẩm: Phương tiện\nTên sản phẩm: " + getName() + descriptionLine()
                + "\nHãng sản xuất: " + manufacturer + "\nSố km đã đi: " + kilometres() + " km";
    }

    private String kilometres() {
        return mileage == Math.rint(mileage) ? String.valueOf((long) mileage) : String.valueOf(mileage);
    }

    @Override
    public double calculateShippingFee() {
        return 500000 + getStartingPrice() * 0.005;
    }
}
