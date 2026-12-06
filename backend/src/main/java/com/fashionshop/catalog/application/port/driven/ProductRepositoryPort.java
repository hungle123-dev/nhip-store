package com.fashionshop.catalog.application.port.driven;

import com.fashionshop.catalog.domain.model.Product;
import com.fashionshop.catalog.domain.valueobject.ProductId;
import com.fashionshop.catalog.domain.valueobject.Slug;
import com.fashionshop.catalog.domain.valueobject.VariantCode;
import com.fashionshop.shared.domain.SkuId;
import java.util.Optional;

/**
 * Port: what the use cases need from storage, in domain words (lesson G3.07 6.3, G3.09 10.1). One per
 * aggregate root; the adapter in {@code persistence} decides how, the domain never knows a database exists.
 */
public interface ProductRepositoryPort {

    Optional<Product> findById(ProductId id);

    /**
     * Writes the product now, not at commit, and returns it as stored (with its new {@code version}). A unique
     * constraint hit comes back as an {@code IdentifierTakenException}; an edit of a version that is no longer
     * current as an optimistic locking failure.
     */
    Product save(Product product);

    boolean existsBySlug(Slug slug);

    boolean existsByVariantCode(VariantCode code);

    boolean existsByGtin(String gtin);

    /** The size with this code, in any product status; codes are unique across the catalog. */
    Optional<SkuId> findSkuIdByCode(String code);
}
