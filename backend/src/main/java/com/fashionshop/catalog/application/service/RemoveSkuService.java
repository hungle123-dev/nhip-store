package com.fashionshop.catalog.application.service;

import com.fashionshop.catalog.application.dto.ProductView;
import com.fashionshop.catalog.application.dto.RemoveSkuCommand;
import com.fashionshop.catalog.application.port.driving.RemoveSkuUseCase;
import com.fashionshop.shared.security.Permissions;
import java.time.Clock;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** US-22: remove a size added by mistake, allowed while the product is a draft. */
@Service
@Transactional
@PreAuthorize(Permissions.CATALOG_WRITE)
class RemoveSkuService implements RemoveSkuUseCase {

    private final ProductEditor editor;
    private final Clock clock;

    RemoveSkuService(ProductEditor editor, Clock clock) {
        this.editor = editor;
        this.clock = clock;
    }

    @Override
    public ProductView execute(RemoveSkuCommand command) {
        var code = ProductEditor.existingVariant(command.code());
        return editor.edit(
                command.productId(),
                command.expectedVersion(),
                product -> product.removeSku(code, command.skuCode(), clock.instant()));
    }
}
