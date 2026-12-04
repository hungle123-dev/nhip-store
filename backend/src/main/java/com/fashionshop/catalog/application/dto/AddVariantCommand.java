package com.fashionshop.catalog.application.dto;

import java.util.UUID;

public record AddVariantCommand(
        UUID productId, long expectedVersion, String code, String colorName, String colorFamily, PriceInput price) {}
