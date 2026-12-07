package com.fashionshop.inventory.infrastructure.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Inventory settings, {@code shop.inventory.*}. Validated so a wrong value stops the application at startup.
 *
 * @param lowStockThreshold BR-25 ⚙5: a size with this many or fewer available is low (INV-10)
 * @param customerLowStockThreshold BR-25 ⚙3: shown to customers as "Sắp hết" at this many or fewer (INV-11)
 */
@Validated
@ConfigurationProperties("shop.inventory")
public record InventoryProperties(
        @Min(0) @Max(1000) int lowStockThreshold,
        @Min(1) @Max(1000) int customerLowStockThreshold) {}
