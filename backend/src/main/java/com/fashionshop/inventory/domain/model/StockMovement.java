package com.fashionshop.inventory.domain.model;

import com.fashionshop.inventory.domain.valueobject.StockChange;
import com.fashionshop.shared.domain.SkuId;
import java.time.Instant;
import java.util.UUID;

/**
 * One line of the stock ledger (INV-05): who changed which size, by how much, why and when. Written once,
 * never changed or removed; the stock on hand is the running total of these lines.
 *
 * @param actor the signed-in user who made the change
 */
public record StockMovement(UUID id, SkuId sku, StockChange change, String actor, Instant at) {}
