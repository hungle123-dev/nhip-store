package com.fashionshop.catalog.application.service;

import com.fashionshop.catalog.CatalogApi;
import com.fashionshop.catalog.SkuLabel;
import com.fashionshop.catalog.application.port.driven.ProductRepositoryPort;
import com.fashionshop.catalog.application.port.driven.SkuLabelPort;
import com.fashionshop.shared.domain.SkuId;
import java.util.Collection;
import java.util.List;
import java.util.Map;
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
    private final SkuLabelPort labels;

    CatalogFacade(ProductRepositoryPort products, SkuLabelPort labels) {
        this.products = products;
        this.labels = labels;
    }

    @Override
    public Optional<SkuId> findByCode(String code) {
        return products.findSkuIdByCode(code);
    }

    @Override
    public Map<SkuId, SkuLabel> describe(Collection<SkuId> skus) {
        return skus.isEmpty() ? Map.of() : labels.describe(skus);
    }

    @Override
    public List<SkuLabel> sizesOnSale(String variantCode) {
        return labels.sizesOnSale(variantCode);
    }
}
