/**
 * Catalog: categories, products, colourways (variants) and sizes (SKUs) (ADR-0003, ADR-0008).
 *
 * <p>Owns the {@code catalog} schema. Other modules refer to a size by {@code SkuId} only, never by
 * object or foreign key (ADR-0001).
 */
@ApplicationModule(displayName = "Catalog")
@NullMarked
package com.fashionshop.catalog;

import org.jspecify.annotations.NullMarked;
import org.springframework.modulith.ApplicationModule;
