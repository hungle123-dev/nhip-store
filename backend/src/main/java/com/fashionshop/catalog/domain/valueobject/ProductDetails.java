package com.fashionshop.catalog.domain.valueobject;

import com.fashionshop.catalog.domain.model.Gender;
import org.jspecify.annotations.Nullable;

/**
 * Everything about a product that is shared by all its colourways (ADR-0003). Text is trimmed here so the
 * same value always has one spelling; format limits (length, blank) are already checked by the web layer.
 *
 * @param description empty while drafting; required before publishing (slice 2b)
 * @param sport {@code null} when no sport applies, e.g. a bag
 * @param maxQuantityPerOrder the most of one size per cart line for this product (BR-10)
 * @param excludedFromPromotions vouchers do not apply, loyalty points still do (BR-06)
 */
public record ProductDetails(
        Slug slug,
        String name,
        String description,
        String material,
        String care,
        CategoryId categoryId,
        Gender gender,
        @Nullable String sport,
        int maxQuantityPerOrder,
        boolean excludedFromPromotions) {

    public ProductDetails {
        name = name.strip();
        description = description.strip();
        material = material.strip();
        care = care.strip();
        sport = sport == null || sport.isBlank() ? null : sport.strip();
        if (name.isEmpty()) {
            throw new IllegalArgumentException("A product needs a name");
        }
    }
}
