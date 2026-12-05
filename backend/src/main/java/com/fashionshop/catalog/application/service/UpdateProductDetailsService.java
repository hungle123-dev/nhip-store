package com.fashionshop.catalog.application.service;

import com.fashionshop.catalog.application.dto.ProductView;
import com.fashionshop.catalog.application.dto.UpdateProductDetailsCommand;
import com.fashionshop.catalog.application.port.driven.ProductRepositoryPort;
import com.fashionshop.catalog.application.port.driving.UpdateProductDetailsUseCase;
import com.fashionshop.catalog.domain.exception.IdentifierTakenException;
import com.fashionshop.shared.security.Permissions;
import java.time.Clock;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** US-22: replace the shared details of a product (name, texts, category, gender, limits). */
@Service
@Transactional
@PreAuthorize(Permissions.CATALOG_WRITE)
class UpdateProductDetailsService implements UpdateProductDetailsUseCase {

    private final ProductEditor editor;
    private final ProductRepositoryPort products;
    private final Clock clock;

    UpdateProductDetailsService(ProductEditor editor, ProductRepositoryPort products, Clock clock) {
        this.editor = editor;
        this.products = products;
        this.clock = clock;
    }

    @Override
    public ProductView execute(UpdateProductDetailsCommand command) {
        var details = editor.details(command.details());
        return editor.edit(command.productId(), command.expectedVersion(), product -> {
            if (!product.slug().equals(details.slug()) && products.existsBySlug(details.slug())) {
                throw IdentifierTakenException.slug(details.slug());
            }
            product.updateDetails(details, editor.policy(), clock.instant());
        });
    }
}
