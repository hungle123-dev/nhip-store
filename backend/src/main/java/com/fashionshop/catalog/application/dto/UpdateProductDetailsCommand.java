package com.fashionshop.catalog.application.dto;

import java.util.UUID;

public record UpdateProductDetailsCommand(UUID productId, long expectedVersion, ProductDetailsInput details) {}
