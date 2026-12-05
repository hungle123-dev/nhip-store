package com.fashionshop.catalog.application.port.driven;

import com.fashionshop.catalog.application.dto.ImageFile;
import com.fashionshop.catalog.domain.valueobject.ImageId;
import com.fashionshop.catalog.domain.valueobject.ImageType;
import com.fashionshop.catalog.domain.valueobject.ProductId;

/**
 * Where image files live (ADR-0012): object storage in production, S3Mock locally. The catalog keeps only
 * the key; the file itself never goes into the database (lesson G6.04 5).
 */
public interface ImageStoragePort {

    /** The key a new image will be stored under. Never reused, so a stored file never changes. */
    String keyFor(ProductId productId, ImageId imageId, ImageType type);

    /**
     * Writes the file. Fails with an unchecked exception if storage is unreachable; the use case then
     * rolls back and nothing points at the file.
     */
    void store(String key, ImageType type, ImageFile file);

    /**
     * IMG-08: deletes the file. Deleting a key that does not exist succeeds, so a retried delete is harmless.
     * Fails with an unchecked exception if storage is unreachable.
     */
    void delete(String key);

    /** IMG-09: an address the storefront can load directly. */
    String publicUrl(String key);
}
