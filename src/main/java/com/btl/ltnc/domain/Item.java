package com.btl.ltnc.domain;

import com.btl.ltnc.common.ItemSpec;
import java.io.Serializable;
import java.util.Map;

/** San pham dau gia. */
public abstract class Item implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final int MAX_DESCRIPTION = 1000;
    private final String itemId;
    private final String name;
    private final String description;
    private final double startingPrice;

    protected Item(String itemId, ItemSpec spec) {
        if (!(spec.startingPrice() > 0) || Double.isInfinite(spec.startingPrice())) {
            throw new IllegalArgumentException("Giá khởi điểm phải lớn hơn 0");
        }
        if (spec.name() == null || spec.name().isBlank()) {
            throw new IllegalArgumentException("Tên sản phẩm không được để trống");
        }
        this.itemId = itemId;
        this.name = spec.name().trim();
        this.description = spec.description() == null ? "" : spec.description().trim();
        if (description.length() > MAX_DESCRIPTION) {
            throw new IllegalArgumentException("Mô tả tối đa " + MAX_DESCRIPTION + " ký tự");
        }
        this.startingPrice = spec.startingPrice();
    }

    public String getItemId() {
        return itemId;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    /** Dong "Mo ta" cho phan chi tiet; rong thi bo qua de khong hien dong trong. */
    protected String descriptionLine() {
        return description.isEmpty() ? "" : "\nMô tả: " + description;
    }

    public double getStartingPrice() {
        return startingPrice;
    }

    public ItemSpec toSpec() {
        return new ItemSpec(name, description, startingPrice, attributes());
    }

    public abstract String getCategory();

    public abstract Map<String, String> attributes();

    public abstract String getItemDetails();

    public abstract double calculateShippingFee();
}
