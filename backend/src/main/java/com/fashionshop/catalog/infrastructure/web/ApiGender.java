package com.fashionshop.catalog.infrastructure.web;

/**
 * Who a product is made for (ADR-0008). API value, part of the published contract.
 *
 * <p>Kept apart from the domain enum of the same name so a rename inside the domain cannot silently break
 * clients (lesson G3.07 8.3). ApiFormatsTest fails if the two ever stop matching.
 */
enum ApiGender {
    MEN,
    WOMEN,
    KIDS,
    UNISEX
}
