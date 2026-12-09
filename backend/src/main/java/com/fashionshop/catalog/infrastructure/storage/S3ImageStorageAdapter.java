package com.fashionshop.catalog.infrastructure.storage;

import com.fashionshop.catalog.application.dto.ImageFileInput;
import com.fashionshop.catalog.application.port.driven.ImageStoragePort;
import com.fashionshop.catalog.domain.valueobject.ImageId;
import com.fashionshop.catalog.domain.valueobject.ImageType;
import com.fashionshop.catalog.domain.valueobject.ProductId;
import java.io.IOException;
import java.io.UncheckedIOException;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

/** Stores image files in an S3-compatible bucket (ADR-0012). */
@Component
class S3ImageStorageAdapter implements ImageStoragePort {

    /**
     * A key never changes content (a new upload gets a new key), so browsers and CDNs may keep a file for a
     * year without asking again.
     */
    static final String CACHE_CONTROL = "public, max-age=31536000, immutable";

    private final S3Client s3;
    private final StorageProperties properties;

    S3ImageStorageAdapter(S3Client s3, StorageProperties properties) {
        this.s3 = s3;
        this.properties = properties;
    }

    @Override
    public String keyFor(ProductId productId, ImageId imageId, ImageType type) {
        return "products/" + productId.value() + "/" + imageId.value() + "." + type.extension();
    }

    @Override
    public void store(String key, ImageType type, ImageFileInput file) {
        var request = PutObjectRequest.builder()
                .bucket(properties.bucket())
                .key(key)
                .contentType(type.mediaType()) // from the detected type, never from what the client sent
                .contentLength(file.size())
                .cacheControl(CACHE_CONTROL)
                .build();
        try (var content = file.open()) {
            s3.putObject(request, RequestBody.fromInputStream(content, file.size()));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read the uploaded file", e);
        }
    }

    /** S3 answers 204 for a key that is not there, which is what makes a retried delete harmless. */
    @Override
    public void delete(String key) {
        s3.deleteObject(request -> request.bucket(properties.bucket()).key(key));
    }

    @Override
    public String publicUrl(String key) {
        var base = properties.publicBaseUrl().toString();
        return (base.endsWith("/") ? base : base + "/") + key;
    }
}
