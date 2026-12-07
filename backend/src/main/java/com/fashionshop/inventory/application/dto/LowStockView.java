package com.fashionshop.inventory.application.dto;

import org.jspecify.annotations.Nullable;

/**
 * INV-10: one size that needs restocking. The labels are null for a size the catalog no longer has (a draft size
 * removed after it was received, ADR-0013); it stays in the list so the totals match the rows.
 */
public record LowStockView(
        @Nullable String skuCode,
        @Nullable String productName,
        @Nullable String colorName,
        @Nullable String size,
        int onHand,
        int reserved,
        int available) {}
