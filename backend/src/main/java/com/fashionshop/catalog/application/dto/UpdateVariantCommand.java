package com.fashionshop.catalog.application.dto;

import java.util.UUID;

public record UpdateVariantCommand(
        UUID productId, long expectedVersion, String code, String colorName, String colorFamily) {}
