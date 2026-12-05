package com.fashionshop.catalog.application.service;

import com.fashionshop.catalog.application.dto.ProductView;
import com.fashionshop.catalog.application.dto.UpdateVariantCommand;
import com.fashionshop.catalog.application.port.driving.UpdateVariantUseCase;
import com.fashionshop.catalog.domain.model.ColorFamily;
import com.fashionshop.shared.security.Permissions;
import java.time.Clock;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** US-22: rename a colourway or change its colour family. The code never changes. */
@Service
@Transactional
@PreAuthorize(Permissions.CATALOG_WRITE)
class UpdateVariantService implements UpdateVariantUseCase {

    private final ProductEditor editor;
    private final Clock clock;

    UpdateVariantService(ProductEditor editor, Clock clock) {
        this.editor = editor;
        this.clock = clock;
    }

    @Override
    public ProductView execute(UpdateVariantCommand command) {
        return editor.edit(
                command.productId(),
                command.expectedVersion(),
                product -> product.changeVariant(
                        ProductEditor.existingVariant(command.code()),
                        command.colorName(),
                        ColorFamily.valueOf(command.colorFamily()),
                        clock.instant()));
    }
}
