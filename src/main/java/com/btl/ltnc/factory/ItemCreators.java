package com.btl.ltnc.factory;

import com.btl.ltnc.common.ItemSpec;
import com.btl.ltnc.domain.Item;
import java.util.Locale;
import java.util.Map;

/** Bang tra creator theo loai; them loai moi chi can them mot dong. */
public final class ItemCreators {
    private static final Map<String, ItemCreator> CREATORS = Map.of(
            "ELECTRONICS", new ElectronicsCreator(),
            "ART", new ArtCreator(),
            "VEHICLE", new VehicleCreator());

    private ItemCreators() {
    }

    public static Item create(String type, String itemId, ItemSpec spec) {
        ItemCreator creator = type == null ? null : CREATORS.get(type.toUpperCase(Locale.ROOT));
        if (creator == null) {
            throw new IllegalArgumentException("Loai san pham khong hop le: " + type);
        }
        return creator.create(itemId, spec);
    }
}
