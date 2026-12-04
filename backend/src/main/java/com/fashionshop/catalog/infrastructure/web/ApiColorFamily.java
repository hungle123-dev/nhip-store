package com.fashionshop.catalog.infrastructure.web;

/**
 * Coarse colour used by the colour filter. API value, part of the published contract.
 *
 * <p>Kept apart from the domain enum of the same name so a rename inside the domain cannot silently break
 * clients (lesson G3.07 8.3). ApiFormatsTest fails if the two ever stop matching.
 */
enum ApiColorFamily {
    BLACK,
    WHITE,
    GREY,
    RED,
    BLUE,
    GREEN,
    YELLOW,
    ORANGE,
    PINK,
    PURPLE,
    BROWN,
    BEIGE,
    MULTI
}
