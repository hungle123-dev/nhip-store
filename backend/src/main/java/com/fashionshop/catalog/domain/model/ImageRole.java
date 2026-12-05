package com.fashionshop.catalog.domain.model;

/**
 * What a photo is used for (IMG-07), worked out from its place in {@link Variant#images()}. It is never
 * stored: with a flag next to the position, the two could disagree, or two photos could both be the main one
 * (lessons G0.17 5, G0.03 6).
 */
public enum ImageRole {
    /** First photo: product cards and link previews. */
    MAIN,
    /** Second photo: shown when the pointer rests on a product card. */
    HOVER,
    /** Every other photo: only on the product page. */
    GALLERY;

    /** @param position zero-based place in the colourway's images */
    public static ImageRole at(int position) {
        if (position < 0) {
            throw new IllegalArgumentException("position must not be negative: " + position);
        }
        return switch (position) {
            case 0 -> MAIN;
            case 1 -> HOVER;
            default -> GALLERY;
        };
    }
}
