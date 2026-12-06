/**
 * Inventory: how many of each size the shop holds and why that number changed (US-23, BR-25).
 *
 * <p>Owns the {@code inventory} schema. Knows a size only by {@code SkuId}, and asks the catalog whether a size
 * exists through {@link com.fashionshop.catalog.CatalogApi} (ADR-0013). Stock changes are single conditional
 * SQL updates, never read-then-write, so concurrent changes are never lost (lesson G4.07 4).
 */
@ApplicationModule(displayName = "Inventory")
@NullMarked
package com.fashionshop.inventory;

import org.jspecify.annotations.NullMarked;
import org.springframework.modulith.ApplicationModule;
