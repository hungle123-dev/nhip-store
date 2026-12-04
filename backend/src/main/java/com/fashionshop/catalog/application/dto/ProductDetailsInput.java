package com.fashionshop.catalog.application.dto;

import org.jspecify.annotations.Nullable;

/**
 * Product details as an admin sends them, in plain values: the web layer knows nothing of domain types.
 * The category is named by its path ({@code giay/chay-bo}); the BR-10 limit is optional (the policy maximum
 * applies when it is left out).
 */
public record ProductDetailsInput(
        String slug,
        String name,
        String description,
        String material,
        String care,
        String category,
        String gender,
        @Nullable String sport,
        @Nullable Integer maxQuantityPerOrder,
        boolean excludedFromPromotions) {}
