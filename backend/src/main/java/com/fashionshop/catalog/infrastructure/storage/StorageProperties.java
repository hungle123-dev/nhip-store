package com.fashionshop.catalog.infrastructure.storage;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Where product images are stored, {@code shop.storage.*} (ADR-0012). Any service with the S3 API works:
 * Cloudflare R2 in production, S3Mock on a developer machine and in integration tests.
 *
 * @param endpoint the S3 API address, e.g. {@code https://<account>.r2.cloudflarestorage.com}
 * @param region {@code auto} for R2; S3Mock accepts any value
 * @param pathStyle {@code true} for S3Mock ({@code host/bucket/key}); R2 also accepts it
 * @param publicBaseUrl the public address of the bucket; an image URL is this plus {@code /} plus its key
 */
@Validated
@ConfigurationProperties("shop.storage")
record StorageProperties(
        @NotNull URI endpoint,
        @NotBlank String region,
        @NotBlank String bucket,
        @NotBlank String accessKey,
        @NotBlank String secretKey,
        boolean pathStyle,
        @NotNull URI publicBaseUrl) {

    @Override
    public String toString() {
        return "StorageProperties[endpoint=" + endpoint + ", bucket=" + bucket + ", secretKey=***]";
    }
}
