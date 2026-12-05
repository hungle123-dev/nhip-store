package com.fashionshop.catalog.application.service;

import com.fashionshop.catalog.application.dto.CreateProductCommand;
import com.fashionshop.catalog.application.dto.ProductView;
import com.fashionshop.catalog.application.port.driven.ProductRepositoryPort;
import com.fashionshop.catalog.application.port.driving.CreateProductUseCase;
import com.fashionshop.catalog.domain.exception.CatalogErrorCode;
import com.fashionshop.catalog.domain.exception.IdentifierTakenException;
import com.fashionshop.catalog.domain.model.Product;
import com.fashionshop.catalog.domain.valueobject.ProductId;
import com.fashionshop.shared.domain.UuidV7;
import com.fashionshop.shared.security.Permissions;
import java.time.Clock;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** US-22: create a product as a draft. Colourways and sizes are added afterwards. */
@Service
@Transactional
@PreAuthorize(Permissions.CATALOG_WRITE)
class CreateProductService implements CreateProductUseCase {

    private final ProductEditor editor;
    private final ProductRepositoryPort products;
    private final Clock clock;

    CreateProductService(ProductEditor editor, ProductRepositoryPort products, Clock clock) {
        this.editor = editor;
        this.products = products;
        this.clock = clock;
    }

    @Override
    public ProductView execute(CreateProductCommand command) {
        var details = editor.details(command.details());
        // A friendly early answer; the unique constraint still decides when two requests race.
        if (products.existsBySlug(details.slug())) {
            throw slugTaken(details.slug().value());
        }
        var product = Product.draft(new ProductId(UuidV7.generate(clock)), details, editor.policy(), clock.instant());
        return editor.view(products.save(product));
    }

    static IdentifierTakenException slugTaken(String slug) {
        return new IdentifierTakenException(CatalogErrorCode.SLUG_TAKEN, "Đường dẫn " + slug + " đã được dùng.", slug);
    }
}
