package com.fashionshop.inventory.domain.valueobject;

/**
 * The stock of one size at one moment. {@code available} is computed, never stored: three numbers that must
 * agree would sooner or later disagree (INV-09).
 *
 * @param onHand items in the warehouse
 * @param reserved items held for orders not yet finished (from M3)
 */
public record StockLevel(int onHand, int reserved) {

    public StockLevel {
        if (reserved < 0 || onHand < reserved) {
            throw new IllegalArgumentException("Need 0 <= reserved <= onHand, got " + reserved + "/" + onHand);
        }
    }

    public int available() {
        return onHand - reserved;
    }
}
