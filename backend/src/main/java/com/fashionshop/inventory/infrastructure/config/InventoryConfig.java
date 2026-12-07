package com.fashionshop.inventory.infrastructure.config;

import com.fashionshop.inventory.domain.valueobject.CustomerLowStockThreshold;
import com.fashionshop.inventory.domain.valueobject.LowStockThreshold;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(InventoryProperties.class)
class InventoryConfig {

    /** The use cases see a plain value, never Spring's configuration types. */
    @Bean
    LowStockThreshold lowStockThreshold(InventoryProperties properties) {
        return new LowStockThreshold(properties.lowStockThreshold());
    }

    @Bean
    CustomerLowStockThreshold customerLowStockThreshold(InventoryProperties properties) {
        return new CustomerLowStockThreshold(properties.customerLowStockThreshold());
    }
}
