package com.fashionshop.shared.domain;

/** A positive number of items of one SKU. Zero or negative quantities are always a bug. */
public record Quantity(int value) {

    public Quantity {
        if (value <= 0) {
            throw new IllegalArgumentException("Quantity must be positive: " + value);
        }
    }

    public static Quantity of(int value) {
        return new Quantity(value);
    }
}
