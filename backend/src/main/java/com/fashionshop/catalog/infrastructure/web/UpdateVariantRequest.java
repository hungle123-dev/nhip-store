package com.fashionshop.catalog.infrastructure.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

record UpdateVariantRequest(
        @NotBlank @Size(max = 100) String colorName,
        @NotNull ApiColorFamily colorFamily) {}
