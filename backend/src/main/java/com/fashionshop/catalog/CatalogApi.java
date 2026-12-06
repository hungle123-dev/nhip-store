package com.fashionshop.catalog;

import com.fashionshop.shared.domain.SkuId;
import java.util.Optional;

/**
 * Part of the catalog's public API: other modules ask here whether a size exists, instead of reading the
 * catalog's tables (ADR-0013, lesson G3.08 3.4). Answers for products in any status: stock is often received
 * before a product goes on sale.
 */
public interface CatalogApi {

    /** The size with this SKU code ({@code RN1024-WHT-42}), or empty when the catalog has none. */
    Optional<SkuId> findByCode(String code);
}
