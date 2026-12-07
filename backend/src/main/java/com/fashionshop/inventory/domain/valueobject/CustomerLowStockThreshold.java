package com.fashionshop.inventory.domain.valueobject;

/**
 * BR-25 ⚙3: a size with this many or fewer available is shown to customers as "Sắp hết" (INV-11). Not the
 * back office's restocking threshold ({@link LowStockThreshold}, ⚙5): the two answer different questions.
 */
public record CustomerLowStockThreshold(int value) {

    public CustomerLowStockThreshold {
        if (value < 1) {
            throw new IllegalArgumentException("The customer low-stock threshold must be at least 1: " + value);
        }
    }
}
