package com.fashionshop.catalog.domain.valueobject;

/**
 * Configurable catalog limits (PRD appendix E, values marked ⚙).
 *
 * @param maxQuantityPerOrder the most of one size a cart line may hold (BR-10, ⚙5). A product may lower it
 *     with its own {@code maxQuantityPerOrder}, never raise it.
 * @param minImagesPerVariant the fewest images a colourway of a product on sale must keep (BR-63, ⚙3): checked
 *     when publishing (CAT-20) and when an image is removed (IMG-08)
 * @param maxImagesPerVariant the most images one colourway may hold (BR-63, ⚙8)
 */
public record CatalogPolicy(int maxQuantityPerOrder, int minImagesPerVariant, int maxImagesPerVariant) {

    public CatalogPolicy {
        if (maxQuantityPerOrder < 1) {
            throw new IllegalArgumentException("maxQuantityPerOrder must be positive: " + maxQuantityPerOrder);
        }
        if (minImagesPerVariant < 1) {
            throw new IllegalArgumentException("minImagesPerVariant must be positive: " + minImagesPerVariant);
        }
        if (maxImagesPerVariant < minImagesPerVariant) {
            // Otherwise no colourway could ever hold enough images to be sold.
            throw new IllegalArgumentException("maxImagesPerVariant (" + maxImagesPerVariant
                    + ") must not be below minImagesPerVariant (" + minImagesPerVariant + ")");
        }
    }
}
