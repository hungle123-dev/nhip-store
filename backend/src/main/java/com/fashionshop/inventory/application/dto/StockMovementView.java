package com.fashionshop.inventory.application.dto;

import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** A recorded stock change and the stock it left behind. */
public record StockMovementView(
        UUID id,
        String skuCode,
        int change,
        String reason,
        @Nullable String note,
        String actor,
        Instant at,
        int onHand,
        int reserved,
        int available) {}
