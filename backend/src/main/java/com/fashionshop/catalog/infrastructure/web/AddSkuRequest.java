package com.fashionshop.catalog.infrastructure.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import org.jspecify.annotations.Nullable;

record AddSkuRequest(
        @NotBlank @Pattern(regexp = ApiFormats.SIZE) String size,
        @NotNull @PositiveOrZero Integer sizeOrder,
        @Nullable @Pattern(regexp = ApiFormats.GTIN) String gtin) {}
