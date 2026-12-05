package com.fashionshop;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Real PostgreSQL (same major version as production, ADR-0002) and an S3 API standing in for R2 (S3Mock,
 * ADR-0012) for integration tests.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    public static final String IMAGE_BUCKET = "it-product-images";

    private static final int S3_PORT = 9090;

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return new PostgreSQLContainer(DockerImageName.parse("postgres:18-alpine"));
    }

    /** The bucket is created at startup, and anyone may read it, like the public R2 bucket. */
    @Bean
    GenericContainer<?> s3Container() {
        return new GenericContainer<>(DockerImageName.parse("adobe/s3mock:5.2.3"))
                .withEnv("COM_ADOBE_TESTING_S3MOCK_STORE_INITIAL_BUCKETS", IMAGE_BUCKET)
                .withExposedPorts(S3_PORT)
                .waitingFor(Wait.forHttp("/").forPort(S3_PORT));
    }

    @Bean
    DynamicPropertyRegistrar storageProperties(GenericContainer<?> s3Container) {
        return registry -> {
            var endpoint = "http://" + s3Container.getHost() + ":" + s3Container.getMappedPort(S3_PORT);
            registry.add("shop.storage.endpoint", () -> endpoint);
            registry.add("shop.storage.region", () -> "us-east-1");
            registry.add("shop.storage.bucket", () -> IMAGE_BUCKET);
            registry.add("shop.storage.access-key", () -> "it");
            registry.add("shop.storage.secret-key", () -> "it");
            registry.add("shop.storage.path-style", () -> "true");
            registry.add("shop.storage.public-base-url", () -> endpoint + "/" + IMAGE_BUCKET);
        };
    }
}
