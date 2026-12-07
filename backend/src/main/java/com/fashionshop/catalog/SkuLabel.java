package com.fashionshop.catalog;

import com.fashionshop.shared.domain.SkuId;

/** How people recognise a size: returned by {@link CatalogApi#describe} for other modules' lists. */
public record SkuLabel(SkuId id, String code, String productName, String colorName, String size) {}
