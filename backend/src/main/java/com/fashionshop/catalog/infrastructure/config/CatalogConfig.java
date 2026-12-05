package com.fashionshop.catalog.infrastructure.config;

import com.fashionshop.catalog.domain.valueobject.CatalogPolicy;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(CatalogProperties.class)
class CatalogConfig {

    /** The domain sees plain values, never Spring's configuration types. */
    @Bean
    CatalogPolicy catalogPolicy(CatalogProperties properties) {
        return new CatalogPolicy(
                properties.maxQuantityPerOrder(), properties.minImagesPerVariant(), properties.maxImagesPerVariant());
    }
}
