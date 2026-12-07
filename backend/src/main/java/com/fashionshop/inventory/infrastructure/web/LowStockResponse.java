package com.fashionshop.inventory.infrastructure.web;

import com.fashionshop.inventory.application.dto.LowStockView;
import org.jspecify.annotations.Nullable;

/** INV-10: one size to restock. The labels are absent for a size the catalog no longer has. */
record LowStockResponse(
        @Nullable String skuCode,
        @Nullable String productName,
        @Nullable String colorName,
        @Nullable String size,
        int onHand,
        int reserved,
        int available) {

    static LowStockResponse from(LowStockView view) {
        return new LowStockResponse(
                view.skuCode(),
                view.productName(),
                view.colorName(),
                view.size(),
                view.onHand(),
                view.reserved(),
                view.available());
    }
}
