package com.fashionshop.catalog.application.service;

import com.fashionshop.catalog.application.dto.ChangeVariantPriceCommand;
import com.fashionshop.catalog.application.dto.ProductView;
import com.fashionshop.catalog.application.port.driving.ChangeVariantPriceUseCase;
import com.fashionshop.shared.security.Permissions;
import java.time.Clock;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** US-22, BR-02: set the list price, and optionally a sale price with its window. */
@Service
@Transactional
@PreAuthorize(Permissions.CATALOG_WRITE)
class ChangeVariantPriceService implements ChangeVariantPriceUseCase {

    private final ProductEditor editor;
    private final Clock clock;

    ChangeVariantPriceService(ProductEditor editor, Clock clock) {
        this.editor = editor;
        this.clock = clock;
    }

    @Override
    public ProductView execute(ChangeVariantPriceCommand command) {
        var code = ProductEditor.existingVariant(command.code());
        var price = ProductEditor.price(command.price());
        return editor.edit(
                command.productId(),
                command.expectedVersion(),
                product -> product.changePrice(code, price, clock.instant()));
    }
}
