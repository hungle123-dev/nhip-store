package com.fashionshop.inventory.application.dto;

import java.util.List;
import org.jspecify.annotations.Nullable;

/** A page of the ledger. {@code next} is null on the last page. */
public record LedgerPageView(
        List<LedgerLineView> lines, @Nullable LedgerCursor next) {

    public LedgerPageView {
        lines = List.copyOf(lines);
    }
}
