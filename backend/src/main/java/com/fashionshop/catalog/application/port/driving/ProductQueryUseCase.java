package com.fashionshop.catalog.application.port.driving;

import com.fashionshop.catalog.application.dto.ProductView;
import java.util.UUID;

/** Reads of the product aggregate for the back office, one method per question. */
public interface ProductQueryUseCase {

    /** One product, any status, with the version to send back in {@code If-Match}. */
    ProductView getProduct(UUID productId);
}
