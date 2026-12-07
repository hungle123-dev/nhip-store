package com.fashionshop.catalog.application.port.driven;

import com.fashionshop.catalog.SkuLabel;
import com.fashionshop.shared.domain.SkuId;
import java.util.Collection;
import java.util.Map;

/** Port: labels of sizes for other modules' lists, read with one query rather than by loading products. */
public interface SkuLabelPort {

    /** Sizes the catalog does not have are left out. */
    Map<SkuId, SkuLabel> describe(Collection<SkuId> skus);
}
