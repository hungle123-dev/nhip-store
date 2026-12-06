package com.fashionshop.inventory.domain.exception;

import com.fashionshop.shared.domain.ErrorCategory;
import com.fashionshop.shared.domain.ErrorCode;

/** Stable error codes of inventory; clients branch on these, never on the message. */
public enum InventoryErrorCode implements ErrorCode {
    SKU_NOT_FOUND(ErrorCategory.NOT_FOUND),
    /** A change of zero, or a receipt that takes stock away. */
    INVALID_STOCK_CHANGE(ErrorCategory.RULE_VIOLATION),
    NOTE_REQUIRED(ErrorCategory.RULE_VIOLATION),
    STOCK_BELOW_RESERVED(ErrorCategory.RULE_VIOLATION);

    private final ErrorCategory category;

    InventoryErrorCode(ErrorCategory category) {
        this.category = category;
    }

    @Override
    public String code() {
        return name();
    }

    @Override
    public ErrorCategory category() {
        return category;
    }
}
