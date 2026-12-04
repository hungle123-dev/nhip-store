package com.fashionshop.catalog.application.dto;

import java.util.UUID;

public record ChangeVariantPriceCommand(UUID productId, long expectedVersion, String code, PriceInput price) {}
