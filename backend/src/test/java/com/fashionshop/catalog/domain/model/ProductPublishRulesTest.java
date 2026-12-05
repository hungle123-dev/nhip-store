package com.fashionshop.catalog.domain.model;

import static com.fashionshop.catalog.domain.CatalogFixtures.NOW;
import static com.fashionshop.catalog.domain.CatalogFixtures.POLICY;
import static com.fashionshop.catalog.domain.CatalogFixtures.as;
import static com.fashionshop.catalog.domain.CatalogFixtures.black;
import static com.fashionshop.catalog.domain.CatalogFixtures.draft;
import static com.fashionshop.catalog.domain.CatalogFixtures.publishableDraft;
import static com.fashionshop.catalog.domain.CatalogFixtures.variantId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fashionshop.catalog.domain.exception.CatalogErrorCode;
import com.fashionshop.catalog.domain.exception.CatalogRuleViolationException;
import com.fashionshop.catalog.domain.valueobject.CatalogPolicy;
import com.fashionshop.catalog.domain.valueobject.ImageId;
import com.fashionshop.catalog.domain.valueobject.ImageType;
import com.fashionshop.catalog.domain.valueobject.NewImage;
import com.fashionshop.catalog.domain.valueobject.ProductDetails;
import com.fashionshop.catalog.domain.valueobject.VariantCode;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** CAT-19, CAT-20: what a product needs to go on sale, and what publishing records. */
class ProductPublishRulesTest {

    private static final VariantCode WHITE = new VariantCode("RN1024-WHT");
    private static final VariantCode BLACK = new VariantCode("RN1024-BLK");
    private static final Instant LATER = NOW.plus(Duration.ofDays(1));

    @Test
    void CAT19_aCompleteDraftGoesOnSaleAndRecordsWhen() {
        var product = publishableDraft();

        product.publish(POLICY, LATER);

        assertThat(product.status()).isEqualTo(ProductStatus.ACTIVE);
        assertThat(product.firstPublishedAt()).contains(LATER);
        assertThat(product.updatedAt()).isEqualTo(LATER);
    }

    /** Otherwise an old product would jump to the top of "newest" (BRW-07). */
    @Test
    void CAT19_anArchivedProductComesBackWithItsFirstPublishingTime() {
        var product = as(publishableDraft(), ProductStatus.ARCHIVED, NOW);

        product.publish(POLICY, LATER);

        assertThat(product.status()).isEqualTo(ProductStatus.ACTIVE);
        assertThat(product.firstPublishedAt()).contains(NOW);
    }

    @Test
    void CAT20_aProductWithoutDescriptionOrColourwayIsRefusedWithBoth() {
        var product = draft();
        product.updateDetails(withDescription(product.details(), "  "), POLICY, NOW);

        assertNotPublishable(product, POLICY, List.of("NO_DESCRIPTION", "NO_COLOURWAY"), Map.of());
    }

    /** One error with every gap, so the admin fixes them all at once instead of one per attempt. */
    @Test
    void CAT20_everyGapOfEveryColourwayComesInOneError() {
        var product = publishableDraft();
        product.removeImage(WHITE, product.variant(WHITE).images().getFirst().id(), POLICY, NOW);
        product.addVariant(variantId(), black(BLACK.value()), NOW);
        addImages(product, BLACK, 3);

        assertNotPublishable(
                product,
                POLICY,
                List.of(),
                Map.of(WHITE.value(), List.of("NOT_ENOUGH_IMAGES"), BLACK.value(), List.of("NO_SIZE")));
    }

    @Test
    void CAT20_aColourwayWithNeitherSizeNorImagesListsBoth() {
        var product = publishableDraft();
        product.addVariant(variantId(), black(BLACK.value()), NOW);

        assertNotPublishable(
                product, POLICY, List.of(), Map.of(BLACK.value(), List.of("NO_SIZE", "NOT_ENOUGH_IMAGES")));
    }

    @Test
    void CAT20_theImageMinimumComesFromThePolicy() {
        var stricter = new CatalogPolicy(5, 4, 8);

        assertNotPublishable(
                publishableDraft(), stricter, List.of(), Map.of(WHITE.value(), List.of("NOT_ENOUGH_IMAGES")));
    }

    @Test
    void storedStatusAndFirstPublishingTimeMustAgree() {
        var draft = publishableDraft();

        assertThatThrownBy(() -> as(draft, ProductStatus.ACTIVE, null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> as(draft, ProductStatus.DRAFT, NOW)).isInstanceOf(IllegalArgumentException.class);
    }

    /** G5.01 9.2: right type, right data, a useful message, and nothing changed. */
    private static void assertNotPublishable(
            Product product, CatalogPolicy policy, List<String> productGaps, Map<String, List<String>> variantGaps) {
        var updatedAt = product.updatedAt();

        assertThatThrownBy(() -> product.publish(policy, LATER))
                .isInstanceOfSatisfying(CatalogRuleViolationException.class, e -> {
                    assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.NOT_PUBLISHABLE);
                    assertThat(e.arguments())
                            .containsEntry("product", productGaps)
                            .containsEntry("variants", variantGaps)
                            .containsEntry("minImages", policy.minImagesPerVariant());
                    assertThat(e).hasMessageContaining("đăng bán");
                });
        assertThat(product.status()).isEqualTo(ProductStatus.DRAFT);
        assertThat(product.firstPublishedAt()).isEmpty();
        assertThat(product.updatedAt()).isEqualTo(updatedAt);
    }

    private static void addImages(Product product, VariantCode code, int count) {
        for (int i = 0; i < count; i++) {
            var id = new ImageId(UUID.randomUUID());
            product.addImage(
                    code, new NewImage(id, ImageType.PNG, "products/p/" + id.value() + ".png", null), POLICY, NOW);
        }
    }

    private static ProductDetails withDescription(ProductDetails d, String description) {
        return new ProductDetails(
                d.slug(),
                d.name(),
                description,
                d.material(),
                d.care(),
                d.categoryId(),
                d.gender(),
                d.sport(),
                d.maxQuantityPerOrder(),
                d.excludedFromPromotions());
    }
}
