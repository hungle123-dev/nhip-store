package com.fashionshop.catalog.domain.valueobject;

/**
 * Configurable catalog limits (PRD appendix E, values marked ⚙).
 *
 * @param maxQuantityPerOrder the most of one size a cart line may hold (BR-10, ⚙5). A product may lower it
 *     with its own {@code maxQuantityPerOrder}, never raise it.
 * @param maxImagesPerVariant the most images one colourway may hold (BR-63, ⚙8)
 */
public record CatalogPolicy(int maxQuantityPerOrder, int maxImagesPerVariant) {

    public CatalogPolicy {
        if (maxQuantityPerOrder < 1) {
            throw new IllegalArgumentException("maxQuantityPerOrder must be positive: " + maxQuantityPerOrder);
        }
        if (maxImagesPerVariant < 1) {
            throw new IllegalArgumentException("maxImagesPerVariant must be positive: " + maxImagesPerVariant);
        }
    }
}
