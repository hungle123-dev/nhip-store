package com.fashionshop.catalog.infrastructure.storage;

import static org.assertj.core.api.Assertions.assertThat;

import com.fashionshop.IntegrationTest;
import com.fashionshop.catalog.application.dto.ImageFileInput;
import com.fashionshop.catalog.domain.TestImages;
import com.fashionshop.catalog.domain.valueobject.ImageId;
import com.fashionshop.catalog.domain.valueobject.ImageType;
import com.fashionshop.catalog.domain.valueobject.ProductId;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** The adapter against a real S3 API (S3Mock in Testcontainers, ADR-0012). */
@IntegrationTest
class S3ImageStorageAdapterIT {

    @Autowired
    S3ImageStorageAdapter storage;

    @Test
    void IMG09_aStoredFileCanBeLoadedFromItsPublicUrl() throws Exception {
        var bytes = TestImages.webp();
        var key = storage.keyFor(new ProductId(UUID.randomUUID()), new ImageId(UUID.randomUUID()), ImageType.WEBP);

        storage.store(key, ImageType.WEBP, file(bytes));

        var response = HttpClient.newHttpClient()
                .send(
                        HttpRequest.newBuilder(URI.create(storage.publicUrl(key)))
                                .build(),
                        HttpResponse.BodyHandlers.ofByteArray());
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).isEqualTo(bytes);
        assertThat(response.headers().firstValue("Content-Type")).hasValue("image/webp");
        assertThat(response.headers().firstValue("Cache-Control")).hasValue(S3ImageStorageAdapter.CACHE_CONTROL);
    }

    @Test
    void IMG08_aDeletedFileIsGoneAndDeletingItAgainSucceeds() throws Exception {
        var key = storage.keyFor(new ProductId(UUID.randomUUID()), new ImageId(UUID.randomUUID()), ImageType.PNG);
        storage.store(key, ImageType.PNG, file(TestImages.png()));

        storage.delete(key);
        storage.delete(key);

        var response = HttpClient.newHttpClient()
                .send(
                        HttpRequest.newBuilder(URI.create(storage.publicUrl(key)))
                                .build(),
                        HttpResponse.BodyHandlers.discarding());
        assertThat(response.statusCode()).isEqualTo(404);
    }

    /** A new upload never overwrites an old file, which is what makes {@code immutable} caching safe. */
    @Test
    void eachImageGetsItsOwnKeyUnderItsProduct() {
        var product = new ProductId(UUID.randomUUID());

        var first = storage.keyFor(product, new ImageId(UUID.randomUUID()), ImageType.JPEG);
        var second = storage.keyFor(product, new ImageId(UUID.randomUUID()), ImageType.JPEG);

        assertThat(first)
                .isNotEqualTo(second)
                .startsWith("products/" + product.value() + "/")
                .endsWith(".jpg");
    }

    private static ImageFileInput file(byte[] bytes) {
        return new ImageFileInput() {
            @Override
            public long size() {
                return bytes.length;
            }

            @Override
            public InputStream open() {
                return new ByteArrayInputStream(bytes);
            }
        };
    }
}
