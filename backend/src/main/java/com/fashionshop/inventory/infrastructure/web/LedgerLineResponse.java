package com.fashionshop.inventory.infrastructure.web;

import com.fashionshop.inventory.application.dto.LedgerLineView;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** INV-09: one ledger line, as written (INV-05). */
record LedgerLineResponse(
        UUID id,
        int change,
        int onHandAfter,
        ApiMovementReason reason,
        @Nullable String note,
        String actor,
        Instant at) {

    static LedgerLineResponse from(LedgerLineView line) {
        return new LedgerLineResponse(
                line.id(),
                line.change(),
                line.onHandAfter(),
                ApiMovementReason.valueOf(line.reason()),
                line.note(),
                line.actor(),
                line.at());
    }
}
