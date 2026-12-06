package com.fashionshop.inventory.application.dto;

import org.jspecify.annotations.Nullable;

/**
 * INV-01, INV-02: change the stock of size {@code skuCode} by {@code change}, for {@code reason}, in plain
 * values: the web layer knows nothing of domain types.
 *
 * @param actor the signed-in user, written to the ledger (INV-05)
 */
public record RecordStockMovementCommand(
        String skuCode, int change, String reason, @Nullable String note, String actor) {}
