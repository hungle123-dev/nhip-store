package com.fashionshop.catalog.domain.exception;

import com.fashionshop.shared.domain.ErrorCategory;
import com.fashionshop.shared.domain.ErrorCode;

/** Stable error codes of the catalog; clients branch on these, never on the message. */
public enum CatalogErrorCode implements ErrorCode {
    PRODUCT_NOT_FOUND(ErrorCategory.NOT_FOUND),
    VARIANT_NOT_FOUND(ErrorCategory.NOT_FOUND),
    SKU_NOT_FOUND(ErrorCategory.NOT_FOUND),
    IMAGE_NOT_FOUND(ErrorCategory.NOT_FOUND),
    /** The category named in the request body does not exist: the request is wrong, the URL is not. */
    CATEGORY_NOT_FOUND(ErrorCategory.RULE_VIOLATION),
    /** The category path in the URL does not exist: 404, unlike {@link #CATEGORY_NOT_FOUND} (NAV-04). */
    CATEGORY_PATH_NOT_FOUND(ErrorCategory.NOT_FOUND),
    CATEGORY_NOT_LEAF(ErrorCategory.RULE_VIOLATION),
    SLUG_TAKEN(ErrorCategory.CONFLICT),
    VARIANT_CODE_TAKEN(ErrorCategory.CONFLICT),
    GTIN_TAKEN(ErrorCategory.CONFLICT),
    DUPLICATE_COLOR(ErrorCategory.CONFLICT),
    DUPLICATE_SIZE(ErrorCategory.CONFLICT),
    INVALID_PRICE(ErrorCategory.RULE_VIOLATION),
    INVALID_SALE_WINDOW(ErrorCategory.RULE_VIOLATION),
    QUANTITY_LIMIT_OUT_OF_RANGE(ErrorCategory.RULE_VIOLATION),
    SLUG_LOCKED(ErrorCategory.RULE_VIOLATION),
    SKU_NOT_REMOVABLE(ErrorCategory.RULE_VIOLATION),
    UNSUPPORTED_IMAGE(ErrorCategory.UNSUPPORTED_CONTENT),
    TOO_MANY_IMAGES(ErrorCategory.RULE_VIOLATION),
    INVALID_IMAGE_ORDER(ErrorCategory.RULE_VIOLATION),
    NOT_ENOUGH_IMAGES(ErrorCategory.RULE_VIOLATION),
    NOT_PUBLISHABLE(ErrorCategory.RULE_VIOLATION),
    INVALID_STATUS_CHANGE(ErrorCategory.RULE_VIOLATION);

    private final ErrorCategory category;

    CatalogErrorCode(ErrorCategory category) {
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
