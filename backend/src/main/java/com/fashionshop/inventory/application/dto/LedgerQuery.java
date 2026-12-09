package com.fashionshop.inventory.application.dto;

import org.jspecify.annotations.Nullable;

/**
 * INV-09: lines of one size's ledger, newest first. Out-of-range limits are clamped rather than refused, like
 * {@code PageRequest}.
 *
 * @param after the last line of the previous page; null for the first page
 */
public record LedgerQuery(String skuCode, @Nullable LedgerCursor after, int limit) {

    public static final int DEFAULT_LIMIT = 20;
    public static final int MAX_LIMIT = 100;

    public LedgerQuery {
        limit = limit < 1 ? DEFAULT_LIMIT : Math.min(limit, MAX_LIMIT);
    }
}
