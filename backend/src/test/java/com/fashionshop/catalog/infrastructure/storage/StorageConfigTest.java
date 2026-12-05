package com.fashionshop.catalog.infrastructure.storage;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import org.junit.jupiter.api.Test;

/**
 * An upload runs inside a database transaction, so the S3 client must give up within a known time
 * (coding-conventions 111). Without these limits a hanging bucket would hold a connection of the pool.
 */
class StorageConfigTest {

    @Test
    void theClientGivesUpWithinBoundedTime() {
        var properties = new StorageProperties(
                URI.create("http://localhost:1"),
                "auto",
                "bucket",
                "key",
                "secret",
                true,
                URI.create("http://localhost:1/bucket"));

        try (var s3 = new StorageConfig().imageStorageClient(properties)) {
            var config = s3.serviceClientConfiguration().overrideConfiguration();

            assertThat(config.apiCallAttemptTimeout()).hasValue(StorageConfig.ATTEMPT_TIMEOUT);
            assertThat(config.apiCallTimeout()).hasValue(StorageConfig.CALL_TIMEOUT);
        }
    }
}
