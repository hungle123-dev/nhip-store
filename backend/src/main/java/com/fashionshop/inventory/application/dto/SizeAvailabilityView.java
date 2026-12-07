package com.fashionshop.inventory.application.dto;

/**
 * One size of {@link AvailabilityView}: a status, not the count (INV-12).
 *
 * @param status the name of a {@code StockStatus}; a string, as the ledger's reason, so the web layer never sees
 *     the domain enum
 */
public record SizeAvailabilityView(String skuCode, String size, String status) {}
