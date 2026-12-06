package com.fashionshop.inventory.infrastructure.web;

import com.fashionshop.inventory.application.dto.StockMovementView;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

/** A recorded stock change, and the stock of the size right after it. */
record StockMovementResponse(
        String id,
        String skuCode,
        int change,
        ApiMovementReason reason,
        @Nullable String note,
        String actor,
        Instant at,
        int onHand,
        int reserved,
        int available) {

    static StockMovementResponse from(StockMovementView v) {
        return new StockMovementResponse(
                v.id().toString(),
                v.skuCode(),
                v.change(),
                ApiMovementReason.valueOf(v.reason()),
                v.note(),
                v.actor(),
                v.at(),
                v.onHand(),
                v.reserved(),
                v.available());
    }
}
