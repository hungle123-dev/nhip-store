package com.fashionshop.inventory.application.dto;

import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** One line of the stock ledger (INV-05), as written: the ledger is never changed afterwards. */
public record LedgerLineView(
        UUID id,
        int change,
        int onHandAfter,
        String reason,
        @Nullable String note,
        String actor,
        Instant at) {

    public LedgerPosition position() {
        return new LedgerPosition(at, id);
    }
}
