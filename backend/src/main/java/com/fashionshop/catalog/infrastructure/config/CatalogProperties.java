package com.fashionshop.catalog.infrastructure.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Catalog settings, {@code shop.catalog.*} (coding-conventions 2.9). Validated so a wrong value stops the
 * application at startup instead of surfacing as odd behaviour later (lesson G4.03 9).
 *
 * @param maxQuantityPerOrder BR-10 ⚙5: the most of one size per cart line. At most 10, the per-order cap.
 * @param minImagesPerVariant BR-63 ⚙3: the fewest images per colourway of a product on sale
 * @param maxImagesPerVariant BR-63 ⚙8: the most images per colourway; never below the minimum
 *     ({@code CatalogPolicy} refuses that at startup)
 */
@Validated
@ConfigurationProperties("shop.catalog")
public record CatalogProperties(
        @Min(1) @Max(10) int maxQuantityPerOrder,
        @Min(1) @Max(20) int minImagesPerVariant,
        @Min(1) @Max(20) int maxImagesPerVariant) {}
