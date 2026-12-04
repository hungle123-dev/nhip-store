package com.fashionshop.catalog.domain.model;

/** Nháp / đang bán / ngừng bán (US-22). Only {@code ACTIVE} products are visible in the shop. */
public enum ProductStatus {
    DRAFT,
    ACTIVE,
    ARCHIVED
}
