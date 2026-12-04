package com.fashionshop.catalog.infrastructure.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

record AddVariantRequest(
        @NotBlank @Size(max = ApiFormats.VARIANT_CODE_MAX) @Pattern(regexp = ApiFormats.VARIANT_CODE)
        String code,

        @NotBlank @Size(max = 100) String colorName,
        @NotNull ApiColorFamily colorFamily,
        @NotNull @Valid PriceRequest price) {}
