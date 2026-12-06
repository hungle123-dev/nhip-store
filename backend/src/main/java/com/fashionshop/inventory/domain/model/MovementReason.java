package com.fashionshop.inventory.domain.model;

/** Why stock changed (INV-03). A fixed list, so reports can count by reason (lesson G0.01 5). */
public enum MovementReason {
    /** Goods received from a supplier; always adds stock. */
    RECEIPT,
    /** A count found more or fewer than the system thought. */
    STOCKTAKE,
    DAMAGED,
    /** A customer return put back on the shelf. */
    RETURNED,
    /** Anything else; needs a note saying what. */
    OTHER
}
