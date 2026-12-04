package com.fashionshop.catalog.application.dto;

import java.time.Instant;
import org.jspecify.annotations.Nullable;

/** A colourway price in whole đồng (BR-01). The BR-02 rules are checked when the service turns it into a VariantPrice. */
public record PriceInput(
        long listPrice,
        @Nullable Long salePrice,
        @Nullable Instant saleStartsAt,
        @Nullable Instant saleEndsAt) {}
