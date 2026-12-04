package com.fashionshop.catalog.application.dto;

import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record AddSkuCommand(
        UUID productId,
        long expectedVersion,
        String code,
        String size,
        int sizeOrder,
        @Nullable String gtin) {}
