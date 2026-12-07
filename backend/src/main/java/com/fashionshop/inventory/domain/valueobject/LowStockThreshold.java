package com.fashionshop.inventory.domain.valueobject;

/** BR-25 ⚙5: a size with this many or fewer available needs restocking (INV-10). */
public record LowStockThreshold(int value) {

    public LowStockThreshold {
        if (value < 0) {
            throw new IllegalArgumentException("A low-stock threshold cannot be negative: " + value);
        }
    }
}
