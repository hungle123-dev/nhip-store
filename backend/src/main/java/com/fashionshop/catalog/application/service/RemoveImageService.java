package com.fashionshop.catalog.application.service;

import com.fashionshop.catalog.application.dto.ProductView;
import com.fashionshop.catalog.application.dto.RemoveImageCommand;
import com.fashionshop.catalog.application.event.ImageRemoved;
import com.fashionshop.catalog.application.port.driving.RemoveImageUseCase;
import com.fashionshop.catalog.domain.valueobject.ImageId;
import com.fashionshop.shared.security.Permissions;
import java.time.Clock;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * IMG-08, IMG-10: removes an image against the version the admin saw. The file is not touched here: calling
 * object storage inside the transaction would hold a database connection, and a delete that ran before a
 * failed commit would leave a row pointing at nothing (coding-conventions 111, lesson G9.05 2). Instead the
 * removal publishes {@link ImageRemoved}, stored with the change, and {@link ImageFileCleaner} deletes the file
 * after the commit.
 */
@Service
@Transactional
@PreAuthorize(Permissions.CATALOG_WRITE)
class RemoveImageService implements RemoveImageUseCase {

    private final ProductEditor editor;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    RemoveImageService(ProductEditor editor, ApplicationEventPublisher events, Clock clock) {
        this.editor = editor;
        this.events = events;
        this.clock = clock;
    }

    @Override
    public ProductView execute(RemoveImageCommand command) {
        var code = ProductEditor.existingVariant(command.code());
        var imageId = new ImageId(command.imageId());
        return editor.edit(command.productId(), command.expectedVersion(), product -> {
            var removed = product.removeImage(code, imageId, editor.policy(), clock.instant());
            events.publishEvent(new ImageRemoved(removed.storageKey()));
        });
    }
}
