package com.fashionshop.inventory.application.dto;

import java.util.List;
import org.jspecify.annotations.Nullable;

/** A page of the ledger. {@code next} is null on the last page. */
public record LedgerPage(
        List<LedgerLineView> lines, @Nullable LedgerPosition next) {

    public LedgerPage {
        lines = List.copyOf(lines);
    }
}
