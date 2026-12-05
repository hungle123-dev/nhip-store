package com.fashionshop.catalog.infrastructure.web;

import com.fashionshop.catalog.application.dto.ProductSummaryView;
import com.fashionshop.catalog.infrastructure.web.ProductResponse.CategoryResponse;
import java.time.Instant;

/**
 * One row of the back-office product list (CAT-24). A list has no single ETag, so each row carries its
 * {@code version}: the screen can tell a row changed since it was loaded without opening the product.
 */
record ProductSummaryResponse(
        String id,
        String slug,
        String name,
        ApiProductStatus status,
        CategoryResponse category,
        int colourwayCount,
        int sizeCount,
        Instant updatedAt,
        long version) {

    static ProductSummaryResponse from(ProductSummaryView v) {
        return new ProductSummaryResponse(
                v.id().toString(),
                v.slug(),
                v.name(),
                ApiProductStatus.valueOf(v.status()),
                new CategoryResponse(v.category().path(), v.category().name()),
                v.colourwayCount(),
                v.sizeCount(),
                v.updatedAt(),
                v.version());
    }
}
