package com.fashionshop.catalog.application.service;

import com.fashionshop.catalog.application.dto.ProductListQuery;
import com.fashionshop.catalog.application.dto.ProductSummaryView;
import com.fashionshop.catalog.application.dto.ProductView;
import com.fashionshop.catalog.application.port.driven.ProductListPort;
import com.fashionshop.catalog.application.port.driving.ProductQueryUseCase;
import com.fashionshop.catalog.domain.model.ProductStatus;
import com.fashionshop.shared.application.Page;
import com.fashionshop.shared.security.Permissions;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Back-office reads of products, any status. STAFF may read too (CAT-27). */
@Service
@Transactional(readOnly = true)
@PreAuthorize(Permissions.CATALOG_READ)
class ProductQueryService implements ProductQueryUseCase {

    private final ProductEditor editor;
    private final ProductListPort productList;

    ProductQueryService(ProductEditor editor, ProductListPort productList) {
        this.editor = editor;
        this.productList = productList;
    }

    @Override
    public ProductView getProduct(UUID productId) {
        return editor.view(editor.load(productId));
    }

    @Override
    public Page<ProductSummaryView> listProducts(ProductListQuery query) {
        var statuses = query.statuses().stream().map(ProductStatus::valueOf).collect(Collectors.toSet());
        return productList.list(new ProductListPort.Criteria(statuses, query.text(), query.page(), query.size()));
    }
}
