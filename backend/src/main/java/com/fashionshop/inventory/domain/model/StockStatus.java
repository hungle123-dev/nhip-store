package com.fashionshop.inventory.domain.model;

/**
 * What a customer is told about a size (INV-11, BR-25): a level, never the number. Stock counts read over time
 * would give away how well each model sells (lesson G8.05 7).
 */
public enum StockStatus {
    IN_STOCK,
    /** Between 1 and the threshold: shown as "Sắp hết". */
    LOW_STOCK,
    /** Nothing available; the size is listed but cannot be chosen (PDP-06). */
    OUT_OF_STOCK;

    /** {@code lowAt} is the highest count still shown as low (BR-25 ⚙3). */
    public static StockStatus of(int available, int lowAt) {
        if (available <= 0) {
            return OUT_OF_STOCK;
        }
        return available <= lowAt ? LOW_STOCK : IN_STOCK;
    }
}
