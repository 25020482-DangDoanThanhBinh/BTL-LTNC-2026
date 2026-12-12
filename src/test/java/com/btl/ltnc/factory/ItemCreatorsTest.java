package com.btl.ltnc.factory;

import com.btl.ltnc.common.ItemSpec;
import com.btl.ltnc.domain.Art;
import com.btl.ltnc.domain.Electronics;
import com.btl.ltnc.domain.Item;
import com.btl.ltnc.domain.Vehicle;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
public class ItemCreatorsTest {
    @Test
    void testCreateValidItemsAndPolymorphicBehavior() {
        Item e = ItemCreators.create("ELECTRONICS", "I1", new ItemSpec("Laptop", "Dep", 10000000, Map.of("brand", "Dell", "warrantyMonths", "12")));
        Item a = ItemCreators.create("ART", "I2", new ItemSpec("Tranh", "Co", 5000000, Map.of("artist", "Hoa Si", "yearCreated", "1980")));
        Item v = ItemCreators.create("VEHICLE", "I3", new ItemSpec("Xe May", "Moi", 40000000, Map.of("manufacturer", "Honda", "mileage", "1200.5")));
        assertInstanceOf(Electronics.class, e);
        assertInstanceOf(Art.class, a);
        assertInstanceOf(Vehicle.class, v);
        assertEquals("ELECTRONICS", e.getCategory());
        assertEquals("ART", a.getCategory());
        assertEquals("VEHICLE", v.getCategory());
        assertTrue(e.calculateShippingFee()>50000);
        assertTrue(a.calculateShippingFee()>100000);
        assertTrue(v.calculateShippingFee()>500000);
    }
    @Test
    void testCreateInvalidOrNullTypeThrowsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, ()->ItemCreators.create(null, "I4", new ItemSpec("A", "B", 1000, Map.of("x", "x", "y", "1"))));
        assertThrows(IllegalArgumentException.class, ()->ItemCreators.create("FOOD", "I5", new ItemSpec("A", "B", 1000, Map.of("x", "x", "y", "1"))));
    }
}
