package com.btl.ltnc.common;

import java.io.Serializable;
import java.util.Map;

/** Du lieu de tao hoac sua san pham. */
public record ItemSpec(String name, String description, double startingPrice, Map<String, String> attrs)
        implements Serializable {
}
