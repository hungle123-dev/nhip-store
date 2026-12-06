package com.fashionshop.catalog.application.service;

import com.fashionshop.catalog.CatalogApi;
import com.fashionshop.catalog.application.port.driven.ProductRepositoryPort;
import com.fashionshop.shared.domain.SkuId;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Answers other modules, not people: the caller's own use case has already checked who may act, so there is
 * no {@code @PreAuthorize} here. It joins the caller's transaction.
 */
@Service
@Transactional(readOnly = true)
class CatalogFacade implements CatalogApi {

    private final ProductRepositoryPort products;

    CatalogFacade(ProductRepositoryPort products) {
        this.products = products;
    }

    @Override
    public Optional<SkuId> findByCode(String code) {
        return products.findSkuIdByCode(code);
    }
}
