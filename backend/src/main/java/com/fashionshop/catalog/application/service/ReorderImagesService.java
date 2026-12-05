package com.fashionshop.catalog.application.service;

import com.fashionshop.catalog.application.dto.ProductView;
import com.fashionshop.catalog.application.dto.ReorderImagesCommand;
import com.fashionshop.catalog.application.port.driving.ReorderImagesUseCase;
import com.fashionshop.catalog.domain.valueobject.ImageId;
import com.fashionshop.shared.security.Permissions;
import java.time.Clock;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** IMG-06, IMG-10: reorders a colourway's images against the version the admin saw. No file is touched. */
@Service
@Transactional
@PreAuthorize(Permissions.CATALOG_WRITE)
class ReorderImagesService implements ReorderImagesUseCase {

    private final ProductEditor editor;
    private final Clock clock;

    ReorderImagesService(ProductEditor editor, Clock clock) {
        this.editor = editor;
        this.clock = clock;
    }

    @Override
    public ProductView execute(ReorderImagesCommand command) {
        var code = ProductEditor.existingVariant(command.code());
        var order = command.imageIds().stream().map(ImageId::new).toList();
        return editor.edit(
                command.productId(),
                command.expectedVersion(),
                product -> product.reorderImages(code, order, clock.instant()));
    }
}
