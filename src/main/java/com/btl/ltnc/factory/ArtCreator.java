package com.btl.ltnc.factory;

import com.btl.ltnc.common.ItemSpec;
import com.btl.ltnc.domain.Art;
import com.btl.ltnc.domain.Item;

/** Tao Art. */
public class ArtCreator implements ItemCreator {
    @Override
    public Item create(String itemId, ItemSpec spec) {
        return new Art(itemId, spec, ItemCreator.attr(spec, "artist"),
                ItemCreator.wholeAttr(spec, "yearCreated", "Năm sáng tác", 1000, java.time.Year.now().getValue()));
    }
}
