package com.fashionshop.inventory.infrastructure.web;

/** Whether a size can be bought (INV-12). API value, part of the published contract, apart from the domain enum. */
enum ApiStockStatus {
    IN_STOCK,
    LOW_STOCK,
    OUT_OF_STOCK
}
