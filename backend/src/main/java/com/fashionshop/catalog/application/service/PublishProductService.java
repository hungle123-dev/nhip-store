package com.fashionshop.catalog.application.service;

import com.fashionshop.catalog.application.dto.ProductView;
import com.fashionshop.catalog.application.dto.PublishProductCommand;
import com.fashionshop.catalog.application.port.driving.PublishProductUseCase;
import com.fashionshop.shared.security.Permissions;
import java.time.Clock;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * CAT-19, CAT-20, CAT-22: publishes against the version the admin saw, so they publish what they checked,
 * not what someone else changed a moment ago. The rules themselves live in {@code Product.publish}.
 */
@Service
@Transactional
@PreAuthorize(Permissions.CATALOG_WRITE)
class PublishProductService implements PublishProductUseCase {

    private final ProductEditor editor;
    private final Clock clock;

    PublishProductService(ProductEditor editor, Clock clock) {
        this.editor = editor;
        this.clock = clock;
    }

    @Override
    public ProductView execute(PublishProductCommand command) {
        return editor.edit(
                command.productId(),
                command.expectedVersion(),
                product -> product.publish(editor.policy(), clock.instant()));
    }
}
