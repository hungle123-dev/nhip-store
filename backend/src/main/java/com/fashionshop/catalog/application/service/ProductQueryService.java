package com.fashionshop.catalog.application.service;

import com.fashionshop.catalog.application.dto.ProductView;
import com.fashionshop.catalog.application.port.driving.ProductQueryUseCase;
import com.fashionshop.shared.security.Permissions;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Back-office reads of products, any status. */
@Service
@Transactional(readOnly = true)
@PreAuthorize(Permissions.CATALOG_READ)
class ProductQueryService implements ProductQueryUseCase {

    private final ProductEditor editor;

    ProductQueryService(ProductEditor editor) {
        this.editor = editor;
    }

    @Override
    public ProductView getProduct(UUID productId) {
        return editor.view(editor.load(productId));
    }
}
