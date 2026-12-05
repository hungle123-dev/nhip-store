package com.fashionshop.catalog.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.fashionshop.catalog.domain.valueobject.CatalogPolicy;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.context.ConfigurationPropertiesAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.validation.autoconfigure.ValidationAutoConfiguration;

/**
 * A wrong BR-10 or BR-63 setting must stop the application at startup, not show up later in carts or
 * uploads (lesson G4.03 9).
 */
class CatalogPropertiesTest {

    private final ApplicationContextRunner context = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    ConfigurationPropertiesAutoConfiguration.class, ValidationAutoConfiguration.class))
            .withUserConfiguration(CatalogConfig.class);

    @Test
    void BR10_policyComesFromConfiguration() {
        context.withPropertyValues(
                        "shop.catalog.max-quantity-per-order=3",
                        "shop.catalog.min-images-per-variant=3",
                        "shop.catalog.max-images-per-variant=8")
                .run(ctx -> assertThat(ctx.getBean(CatalogPolicy.class).maxQuantityPerOrder())
                        .isEqualTo(3));
    }

    @Test
    void BR10_limitAboveTheOrderCapStopsStartup() {
        context.withPropertyValues(
                        "shop.catalog.max-quantity-per-order=11",
                        "shop.catalog.min-images-per-variant=3",
                        "shop.catalog.max-images-per-variant=8")
                .run(ctx -> assertThat(ctx).hasFailed());
    }

    @Test
    void IMG04_imageCapComesFromConfiguration() {
        context.withPropertyValues(
                        "shop.catalog.max-quantity-per-order=5",
                        "shop.catalog.min-images-per-variant=3",
                        "shop.catalog.max-images-per-variant=6")
                .run(ctx -> assertThat(ctx.getBean(CatalogPolicy.class).maxImagesPerVariant())
                        .isEqualTo(6));
    }

    /** A cap below the minimum would make every colourway unpublishable (CAT-20) and every image unremovable. */
    @Test
    void IMG04_anImageCapBelowThePublishingMinimumStopsStartup() {
        context.withPropertyValues(
                        "shop.catalog.max-quantity-per-order=5",
                        "shop.catalog.min-images-per-variant=3",
                        "shop.catalog.max-images-per-variant=2")
                .run(ctx -> assertThat(ctx).hasFailed());
    }

    @Test
    void IMG08_theMinimumToKeepComesFromConfiguration() {
        context.withPropertyValues(
                        "shop.catalog.max-quantity-per-order=5",
                        "shop.catalog.min-images-per-variant=4",
                        "shop.catalog.max-images-per-variant=8")
                .run(ctx -> assertThat(ctx.getBean(CatalogPolicy.class).minImagesPerVariant())
                        .isEqualTo(4));
    }

    @Test
    void missingLimitStopsStartup() {
        context.run(ctx -> assertThat(ctx).hasFailed());
    }
}
