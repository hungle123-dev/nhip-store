package com.fashionshop.catalog.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.fashionshop.catalog.domain.valueobject.CatalogPolicy;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.context.ConfigurationPropertiesAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.validation.autoconfigure.ValidationAutoConfiguration;

/** A wrong BR-10 setting must stop the application at startup, not show up later in carts (lesson G4.03 9). */
class CatalogPropertiesTest {

    private final ApplicationContextRunner context = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    ConfigurationPropertiesAutoConfiguration.class, ValidationAutoConfiguration.class))
            .withUserConfiguration(CatalogConfig.class);

    @Test
    void BR10_policyComesFromConfiguration() {
        context.withPropertyValues("shop.catalog.max-quantity-per-order=3")
                .run(ctx -> assertThat(ctx.getBean(CatalogPolicy.class).maxQuantityPerOrder())
                        .isEqualTo(3));
    }

    @Test
    void BR10_limitAboveTheOrderCapStopsStartup() {
        context.withPropertyValues("shop.catalog.max-quantity-per-order=11")
                .run(ctx -> assertThat(ctx).hasFailed());
    }

    @Test
    void missingLimitStopsStartup() {
        context.run(ctx -> assertThat(ctx).hasFailed());
    }
}
