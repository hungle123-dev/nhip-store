package com.fashionshop.catalog.infrastructure.web;

import com.fashionshop.catalog.application.dto.PriceInput;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

/** A colourway price in whole đồng (BR-01); the sale rules of BR-02 are checked by the domain. */
record PriceRequest(
        @NotNull @Positive Long listPrice,
        @Nullable @Positive Long salePrice,
        @Nullable Instant saleStartsAt,
        @Nullable Instant saleEndsAt) {

    PriceInput toInput() {
        return new PriceInput(listPrice, salePrice, saleStartsAt, saleEndsAt);
    }
}
