package com.fashionshop.catalog.application.service;

import com.fashionshop.catalog.application.dto.ArchiveProductCommand;
import com.fashionshop.catalog.application.dto.ProductView;
import com.fashionshop.catalog.application.port.driving.ArchiveProductUseCase;
import com.fashionshop.shared.security.Permissions;
import java.time.Clock;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * CAT-21, CAT-22: archives against the version the admin saw. Nothing is announced yet: the listing read model
 * that must react (BRW-11) arrives in slice 6, and the event is designed with it (lesson G3.09 9.4).
 */
@Service
@Transactional
@PreAuthorize(Permissions.CATALOG_WRITE)
class ArchiveProductService implements ArchiveProductUseCase {

    private final ProductEditor editor;
    private final Clock clock;

    ArchiveProductService(ProductEditor editor, Clock clock) {
        this.editor = editor;
        this.clock = clock;
    }

    @Override
    public ProductView execute(ArchiveProductCommand command) {
        return editor.edit(command.productId(), command.expectedVersion(), product -> product.archive(clock.instant()));
    }
}
