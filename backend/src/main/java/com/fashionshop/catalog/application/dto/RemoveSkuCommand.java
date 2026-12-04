package com.fashionshop.catalog.application.dto;

import java.util.UUID;

public record RemoveSkuCommand(UUID productId, long expectedVersion, String code, String skuCode) {}
