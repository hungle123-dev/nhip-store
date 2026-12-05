package com.fashionshop.catalog.application.service;

import com.fashionshop.catalog.application.dto.AddVariantCommand;
import com.fashionshop.catalog.application.dto.ProductView;
import com.fashionshop.catalog.application.port.driven.ProductRepositoryPort;
import com.fashionshop.catalog.application.port.driving.AddVariantUseCase;
import com.fashionshop.catalog.domain.exception.IdentifierTakenException;
import com.fashionshop.catalog.domain.model.ColorFamily;
import com.fashionshop.catalog.domain.valueobject.NewVariant;
import com.fashionshop.catalog.domain.valueobject.VariantCode;
import com.fashionshop.catalog.domain.valueobject.VariantId;
import com.fashionshop.shared.domain.UuidV7;
import com.fashionshop.shared.security.Permissions;
import java.time.Clock;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** US-22: add a colourway with its price. Its code is unique across the whole catalog (it is in the URL). */
@Service
@Transactional
@PreAuthorize(Permissions.CATALOG_WRITE)
class AddVariantService implements AddVariantUseCase {

    private final ProductEditor editor;
    private final ProductRepositoryPort products;
    private final Clock clock;

    AddVariantService(ProductEditor editor, ProductRepositoryPort products, Clock clock) {
        this.editor = editor;
        this.products = products;
        this.clock = clock;
    }

    @Override
    public ProductView execute(AddVariantCommand command) {
        var spec = new NewVariant(
                new VariantCode(command.code()),
                command.colorName(),
                ColorFamily.valueOf(command.colorFamily()),
                ProductEditor.price(command.price()));
        var variantId = new VariantId(UuidV7.generate(clock));
        return editor.edit(command.productId(), command.expectedVersion(), product -> {
            // After the version check: an outdated request is 412 whatever else is wrong with it (GEN-11).
            if (products.existsByVariantCode(spec.code())) {
                throw IdentifierTakenException.variantCode(spec.code());
            }
            product.addVariant(variantId, spec, clock.instant());
        });
    }
}
