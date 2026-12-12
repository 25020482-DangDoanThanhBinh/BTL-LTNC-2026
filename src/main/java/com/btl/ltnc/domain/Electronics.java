package com.btl.ltnc.domain;

import com.btl.ltnc.common.ItemSpec;
import java.util.Map;

/** San pham loai ELECTRONICS. */
public class Electronics extends Item {
    private static final long serialVersionUID = 1L;
    private final String brand;
    private final int warrantyMonths;

    public Electronics(String itemId, ItemSpec spec, String brand, int warrantyMonths) {
        super(itemId, spec);
        this.brand = brand;
        this.warrantyMonths = warrantyMonths;
    }

    @Override
    public String getCategory() {
        return "ELECTRONICS";
    }

    @Override
    public Map<String, String> attributes() {
        return Map.of("brand", String.valueOf(brand), "warrantyMonths", String.valueOf(warrantyMonths));
    }

    @Override
    public String getItemDetails() {
        return "[Do dien tu] " + getName() + " - Hang: " + brand + " - Bao hanh: " + warrantyMonths + " thang";
    }

    @Override
    public double calculateShippingFee() {
        return 50000 + getStartingPrice() * 0.01;
    }
}
