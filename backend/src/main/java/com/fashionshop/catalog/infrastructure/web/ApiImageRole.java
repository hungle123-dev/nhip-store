package com.fashionshop.catalog.infrastructure.web;

/**
 * What a photo is used for (IMG-07). API value, part of the published contract; kept apart from the domain
 * enum of the same name (lesson G3.07 8.3). ApiFormatsTest fails if the two ever stop matching.
 */
enum ApiImageRole {
    /** First photo: product cards and link previews. */
    MAIN,
    /** Second photo: shown when the pointer rests on a product card. */
    HOVER,
    /** Every other photo: only on the product page. */
    GALLERY
}
