package com.fashionshop.catalog.domain.model;

import com.fashionshop.catalog.domain.exception.CatalogErrorCode;
import com.fashionshop.catalog.domain.exception.CatalogRuleViolationException;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * The status table of US-22, one row per admin action: where it may start and where it ends (lesson G3.05
 * 3.3). Any other start is a wrong move, not a no-op (CAT-22): the admin's screen is out of date, and they
 * should hear about it.
 */
enum StatusChange {
    /** CAT-19: a draft goes on sale; an archived product comes back. */
    PUBLISH(ProductStatus.ACTIVE, EnumSet.of(ProductStatus.DRAFT, ProductStatus.ARCHIVED)),
    /** CAT-21: only a product on sale can be taken off; a draft was never on sale. */
    ARCHIVE(ProductStatus.ARCHIVED, EnumSet.of(ProductStatus.ACTIVE));

    private final ProductStatus target;
    private final Set<ProductStatus> allowedFrom;

    StatusChange(ProductStatus target, Set<ProductStatus> allowedFrom) {
        this.target = target;
        this.allowedFrom = allowedFrom;
    }

    /** The status after this change, or a CAT-22 error when {@code current} is not a valid start. */
    ProductStatus from(ProductStatus current) {
        if (!allowedFrom.contains(current)) {
            throw new CatalogRuleViolationException(
                    CatalogErrorCode.INVALID_STATUS_CHANGE,
                    "Không thể chuyển sản phẩm từ " + current + " sang " + target + ".",
                    Map.of("action", name(), "from", current.name(), "to", target.name()));
        }
        return target;
    }
}
