package com.fashionshop.catalog;

import com.fashionshop.shared.domain.SkuId;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Part of the catalog's public API: other modules ask here whether a size exists, instead of reading the
 * catalog's tables (ADR-0013, lesson G3.08 3.4). Answers for products in any status: stock is often received
 * before a product goes on sale.
 */
public interface CatalogApi {

    /** The size with this SKU code ({@code RN1024-WHT-42}), or empty when the catalog has none. */
    Optional<SkuId> findByCode(String code);

    /**
     * The labels of many sizes in one call, for a page of another module's list (INV-10): one query per page,
     * not one per row. A size the catalog no longer has is missing from the map.
     */
    Map<SkuId, SkuLabel> describe(Collection<SkuId> skus);

    /**
     * The sizes of a colourway customers may see, in display order ({@code sizeOrder}). Empty when no such
     * colourway is on sale: unknown, draft and archived are not told apart. A colourway on sale always has a
     * size (CAT-20), so empty never means "on sale without sizes".
     */
    List<SkuLabel> sizesOnSale(String variantCode);
}
