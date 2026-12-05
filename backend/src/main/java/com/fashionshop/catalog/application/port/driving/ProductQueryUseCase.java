package com.fashionshop.catalog.application.port.driving;

import com.fashionshop.catalog.application.dto.ProductListQuery;
import com.fashionshop.catalog.application.dto.ProductSummaryView;
import com.fashionshop.catalog.application.dto.ProductView;
import com.fashionshop.shared.application.Page;
import java.util.UUID;

/** Reads of the product aggregate for the back office, one method per question. */
public interface ProductQueryUseCase {

    /** One product, any status, with the version to send back in {@code If-Match}. */
    ProductView getProduct(UUID productId);

    /** CAT-24, CAT-28, CAT-29: products in every status, newest change first, filtered and paged. */
    Page<ProductSummaryView> listProducts(ProductListQuery query);
}
