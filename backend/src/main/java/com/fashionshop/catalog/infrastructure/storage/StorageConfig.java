package com.fashionshop.catalog.infrastructure.storage;

import java.time.Duration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

/**
 * The S3 client for product images (ADR-0012). An upload runs inside the use case's transaction, so a slow or
 * unreachable bucket must fail within a known time instead of holding a database connection (coding-conventions
 * 111). The SDK's standard retry policy stays on: at most 3 attempts with backoff, each bounded below.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(StorageProperties.class)
class StorageConfig {

    /** Opening a connection to the bucket. */
    static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(2);
    /** No byte read or written for this long: the connection is dead. */
    static final Duration SOCKET_TIMEOUT = Duration.ofSeconds(10);
    /** One attempt, a 5 MB upload included (IMG-02). */
    static final Duration ATTEMPT_TIMEOUT = Duration.ofSeconds(15);
    /** All attempts together: the longest an admin waits before the upload fails. */
    static final Duration CALL_TIMEOUT = Duration.ofSeconds(30);

    @Bean(destroyMethod = "close")
    S3Client imageStorageClient(StorageProperties properties) {
        return S3Client.builder()
                .endpointOverride(properties.endpoint())
                .region(Region.of(properties.region()))
                .forcePathStyle(properties.pathStyle())
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(properties.accessKey(), properties.secretKey())))
                .httpClientBuilder(UrlConnectionHttpClient.builder()
                        .connectionTimeout(CONNECT_TIMEOUT)
                        .socketTimeout(SOCKET_TIMEOUT))
                .overrideConfiguration(
                        config -> config.apiCallAttemptTimeout(ATTEMPT_TIMEOUT).apiCallTimeout(CALL_TIMEOUT))
                .build();
    }
}
