package com.fashionshop.catalog.infrastructure.web;

import com.fashionshop.catalog.application.dto.ProductDetailsInput;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

/**
 * Body of {@code POST /admin/products} and {@code PUT /admin/products/{id}}: PUT replaces the whole set of
 * details, so both take the same shape. Format is checked here (400); business rules in the domain (422).
 */
record ProductDetailsRequest(
        @NotBlank @Size(max = ApiFormats.SLUG_MAX) @Pattern(regexp = ApiFormats.SLUG)
        String slug,

        @NotBlank @Size(max = 200) String name,
        @NotNull @Size(max = 5000) String description,
        @NotNull @Size(max = 500) String material,
        @NotNull @Size(max = 500) String care,

        @NotBlank @Pattern(regexp = ApiFormats.CATEGORY_PATH)
        String category,

        @NotNull ApiGender gender,
        @Nullable @Size(max = 60) String sport,
        @Nullable @Min(1) @Max(10) Integer maxQuantityPerOrder,
        @Nullable Boolean excludedFromPromotions) {

    ProductDetailsInput toInput() {
        return new ProductDetailsInput(
                slug,
                name,
                description,
                material,
                care,
                category,
                gender.name(),
                sport,
                maxQuantityPerOrder,
                Boolean.TRUE.equals(excludedFromPromotions));
    }
}
