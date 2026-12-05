package com.fashionshop.catalog.infrastructure.web;

import com.fashionshop.catalog.application.dto.ProductListQuery;
import com.fashionshop.shared.web.PageQuery;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

/**
 * Query parameters of the back-office product list. An unknown {@code status} or a {@code q} over 100
 * characters is a 400 that names the field (CAT-28, CAT-29); {@code page} and {@code size} are clamped
 * instead (GEN-07).
 */
record ProductListParams(
        @Nullable Integer page,
        @Nullable Integer size,
        @Nullable List<ApiProductStatus> status,
        @Nullable @Size(max = 100) String q) {

    ProductListQuery toQuery() {
        var paging = PageQuery.of(page, size);
        var statuses = status == null
                ? Set.<String>of()
                : status.stream().map(ApiProductStatus::name).collect(Collectors.toSet());
        return new ProductListQuery(paging.page(), paging.size(), statuses, q);
    }
}
