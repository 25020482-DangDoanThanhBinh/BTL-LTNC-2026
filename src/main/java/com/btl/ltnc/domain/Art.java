package com.btl.ltnc.domain;

import com.btl.ltnc.common.ItemSpec;
import java.util.Map;

/** San pham loai ART. */
public class Art extends Item {
    private static final long serialVersionUID = 1L;
    private final String artist;
    private final int yearCreated;

    public Art(String itemId, ItemSpec spec, String artist, int yearCreated) {
        super(itemId, spec);
        this.artist = artist;
        this.yearCreated = yearCreated;
    }

    @Override
    public String getCategory() {
        return "ART";
    }

    @Override
    public Map<String, String> attributes() {
        return Map.of("artist", String.valueOf(artist), "yearCreated", String.valueOf(yearCreated));
    }

    @Override
    public String getItemDetails() {
        return "Loại sản phẩm: Nghệ thuật\nTên sản phẩm: " + getName() + descriptionLine()
                + "\nHọa sĩ: " + artist + "\nNăm sáng tác: " + yearCreated;
    }

    @Override
    public double calculateShippingFee() {
        return 100000 + getStartingPrice() * 0.02;
    }
}
