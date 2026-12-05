package com.fashionshop.catalog.application.port.driven;

import com.fashionshop.catalog.application.dto.ProductSummaryView;
import com.fashionshop.catalog.domain.model.ProductStatus;
import com.fashionshop.shared.application.Page;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * Port: the back-office product list (CAT-24). A read model, not the aggregate: the adapter answers it with
 * one SQL query for the rows and one for the total, instead of loading and mapping whole products.
 */
public interface ProductListPort {

    /** Rows sorted by last change, newest first, then by ID so the order never ties. */
    Page<ProductSummaryView> list(Criteria criteria);

    /**
     * @param statuses statuses to keep; empty means every status
     * @param text plain text matched inside name or slug, ignoring case and accents; never a pattern
     */
    record Criteria(Set<ProductStatus> statuses, @Nullable String text, int page, int size) {

        public Criteria {
            statuses = Set.copyOf(statuses);
        }

        public long offset() {
            return (long) (page - 1) * size;
        }
    }
}
