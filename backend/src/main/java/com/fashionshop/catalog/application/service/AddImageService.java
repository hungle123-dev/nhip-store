package com.fashionshop.catalog.application.service;

import com.fashionshop.catalog.application.dto.AddImageCommand;
import com.fashionshop.catalog.application.dto.ImageFile;
import com.fashionshop.catalog.application.dto.ProductView;
import com.fashionshop.catalog.application.port.driven.ImageStoragePort;
import com.fashionshop.catalog.application.port.driving.AddImageUseCase;
import com.fashionshop.catalog.domain.valueobject.ImageId;
import com.fashionshop.catalog.domain.valueobject.ImageType;
import com.fashionshop.catalog.domain.valueobject.NewImage;
import com.fashionshop.shared.domain.UuidV7;
import com.fashionshop.shared.security.Permissions;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Clock;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * IMG-01 → IMG-05: add a photo to a colourway. The steps follow ADR-0012:
 *
 * <ol>
 *   <li>recognise the format from the file's first bytes (IMG-03);
 *   <li>load the product, check {@code If-Match} and the product's rules (IMG-04, IMG-10);
 *   <li>store the file;
 *   <li>save the row.
 * </ol>
 *
 * <p>Storing before saving means a failed save leaves at worst an unreferenced file, never a row that points
 * at nothing (lesson G9.05 2).
 */
@Service
@Transactional
@PreAuthorize(Permissions.CATALOG_WRITE)
class AddImageService implements AddImageUseCase {

    private final ProductEditor editor;
    private final ImageStoragePort storage;
    private final Clock clock;

    AddImageService(ProductEditor editor, ImageStoragePort storage, Clock clock) {
        this.editor = editor;
        this.storage = storage;
        this.clock = clock;
    }

    @Override
    public ProductView execute(AddImageCommand command) {
        var type = ImageType.detect(header(command.file()));
        var imageId = new ImageId(UuidV7.generate(clock));
        var code = ProductEditor.existingVariant(command.code());
        return editor.edit(command.productId(), command.expectedVersion(), product -> {
            var key = storage.keyFor(product.id(), imageId, type);
            product.addImage(code, new NewImage(imageId, type, key, command.alt()), editor.policy(), clock.instant());
            storage.store(key, type, command.file());
        });
    }

    private static byte[] header(ImageFile file) {
        try (var in = file.open()) {
            return in.readNBytes(ImageType.HEADER_LENGTH);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read the uploaded file", e);
        }
    }
}
