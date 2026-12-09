package com.fashionshop.inventory.infrastructure.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

/**
 * INV-01 → INV-03. Format only; the business rules (not zero, a receipt adds, OTHER needs a note) answer 422.
 *
 * @param change added to the stock on hand, negative to take away; at most {@value #MAX_CHANGE} either way,
 *     far above any real delivery and well inside the column's range
 */
record StockMovementRequest(
        @NotNull @Min(-MAX_CHANGE) @Max(MAX_CHANGE) Integer change,
        @NotNull ApiMovementReason reason,
        @Nullable @Size(max = MAX_NOTE) String note) {

    static final int MAX_CHANGE = 100_000;

    /** The domain's own limit, repeated because this layer does not see the domain; a test keeps them equal. */
    static final int MAX_NOTE = 500;
}
