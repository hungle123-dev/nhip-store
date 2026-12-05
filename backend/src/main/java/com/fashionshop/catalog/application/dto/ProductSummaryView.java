package com.fashionshop.catalog.application.dto;

import com.fashionshop.catalog.application.dto.ProductView.CategoryView;
import java.time.Instant;
import java.util.UUID;

/**
 * One row of the back-office product list (CAT-24). Counts instead of colourways and sizes, so a page is
 * built by one query and never loads 24 aggregates.
 */
public record ProductSummaryView(
        UUID id,
        String slug,
        String name,
        String status,
        CategoryView category,
        int colourwayCount,
        int sizeCount,
        Instant updatedAt,
        long version) {}
