package com.fashionshop.inventory.infrastructure.web;

/**
 * Why stock changed (INV-03). API value, part of the published contract; kept apart from the domain enum so
 * the domain can change without breaking clients.
 */
enum ApiMovementReason {
    RECEIPT,
    STOCKTAKE,
    DAMAGED,
    RETURNED,
    OTHER
}
