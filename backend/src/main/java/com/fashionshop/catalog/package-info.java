/**
 * Catalog: categories, products, colourways (variants), sizes (SKUs) and colourway photos (ADR-0003, ADR-0008,
 * ADR-0012).
 *
 * <p>Owns the {@code catalog} schema. Other modules refer to a size by {@code SkuId} only, never by
 * object or foreign key (ADR-0001).
 *
 * <p>Public API for other modules: {@link com.fashionshop.catalog.CatalogApi}, to check that a size exists
 * (ADR-0013). Publishes no events yet.
 */
@ApplicationModule(displayName = "Catalog")
@NullMarked
package com.fashionshop.catalog;

import org.jspecify.annotations.NullMarked;
import org.springframework.modulith.ApplicationModule;
