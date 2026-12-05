package com.fashionshop.catalog.domain.model;

import static com.fashionshop.catalog.domain.CatalogFixtures.NOW;
import static com.fashionshop.catalog.domain.CatalogFixtures.POLICY;
import static com.fashionshop.catalog.domain.CatalogFixtures.details;
import static com.fashionshop.catalog.domain.CatalogFixtures.variantId;
import static com.fashionshop.catalog.domain.CatalogFixtures.white;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fashionshop.catalog.domain.exception.CatalogErrorCode;
import com.fashionshop.catalog.domain.exception.CatalogItemNotFoundException;
import com.fashionshop.catalog.domain.exception.CatalogRuleViolationException;
import com.fashionshop.catalog.domain.valueobject.ImageId;
import com.fashionshop.catalog.domain.valueobject.ImageType;
import com.fashionshop.catalog.domain.valueobject.NewImage;
import com.fashionshop.catalog.domain.valueobject.ProductId;
import com.fashionshop.catalog.domain.valueobject.VariantCode;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

/** BR-63 inside the aggregate: where a new image goes, how many fit, and what it says to a screen reader. */
class ProductImageRulesTest {

    private static final VariantCode WHITE = new VariantCode("RN1024-WHT");

    @Test
    void IMG01_aNewImageGoesLastAndTheProductCountsAsChanged() {
        var product = withWhite("Giày chạy bộ Nhịp Run");
        var first = product.addImage(WHITE, image(null), POLICY, NOW);
        var later = NOW.plus(Duration.ofMinutes(5));

        var second = product.addImage(WHITE, image(null), POLICY, later);

        assertThat(product.variant(WHITE).images()).containsExactly(first, second);
        assertThat(product.updatedAt()).isEqualTo(later);
    }

    @Test
    void IMG04_aColourwayTakesAtMostEightImages() {
        var product = withWhite("Giày chạy bộ Nhịp Run");
        for (int i = 0; i < POLICY.maxImagesPerVariant(); i++) {
            product.addImage(WHITE, image(null), POLICY, NOW);
        }

        assertThatThrownBy(() -> product.addImage(WHITE, image(null), POLICY, NOW))
                .isInstanceOfSatisfying(
                        CatalogRuleViolationException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.TOO_MANY_IMAGES));
        assertThat(product.variant(WHITE).images()).hasSize(8);
    }

    @Test
    void IMG05_withoutAltTheImageIsDescribedAsProductAndColour() {
        var product = withWhite("Giày chạy bộ Nhịp Run");

        var added = product.addImage(WHITE, image("   "), POLICY, NOW);

        assertThat(added.alt()).isEqualTo("Giày chạy bộ Nhịp Run – Trắng");
    }

    @Test
    void IMG05_aGivenAltIsKeptWithoutItsSurroundingSpaces() {
        var product = withWhite("Giày chạy bộ Nhịp Run");

        var added = product.addImage(WHITE, image("  Mặt bên đế giày  "), POLICY, NOW);

        assertThat(added.alt()).isEqualTo("Mặt bên đế giày");
    }

    @Test
    void IMG05_aDefaultAltNeverExceeds150Characters() {
        var product = withWhite("N".repeat(148));

        var added = product.addImage(WHITE, image(null), POLICY, NOW);

        assertThat(added.alt()).hasSizeLessThanOrEqualTo(ProductImage.MAX_ALT_LENGTH);
    }

    @Test
    void anImageForAnUnknownColourwayIsNotFound() {
        var product = withWhite("Giày chạy bộ Nhịp Run");

        assertThatThrownBy(() -> product.addImage(new VariantCode("RN1024-BLK"), image(null), POLICY, NOW))
                .isInstanceOf(CatalogItemNotFoundException.class);
    }

    @Test
    void IMG06_theImagesTakeTheOrderGivenAndTheProductCountsAsChanged() {
        var product = withWhite("Giày chạy bộ Nhịp Run");
        var a = product.addImage(WHITE, image(null), POLICY, NOW);
        var b = product.addImage(WHITE, image(null), POLICY, NOW);
        var c = product.addImage(WHITE, image(null), POLICY, NOW);
        var later = NOW.plus(Duration.ofMinutes(5));

        product.reorderImages(WHITE, List.of(c.id(), a.id(), b.id()), later);

        assertThat(product.variant(WHITE).images()).containsExactly(c, a, b);
        assertThat(product.updatedAt()).isEqualTo(later);
    }

    /** PUT is idempotent: the same order twice is one change, not two (lesson G4.01 4). */
    @Test
    void IMG06_theCurrentOrderAgainIsNotAChange() {
        var product = withWhite("Giày chạy bộ Nhịp Run");
        var a = product.addImage(WHITE, image(null), POLICY, NOW);
        var b = product.addImage(WHITE, image(null), POLICY, NOW);

        product.reorderImages(WHITE, List.of(a.id(), b.id()), NOW.plus(Duration.ofMinutes(5)));

        assertThat(product.updatedAt()).isEqualTo(NOW);
    }

    /** Boundary pairs around "each image exactly once" (lesson G5.01 5.4): one short, one extra, one twice. */
    @Test
    void IMG06_aListMissingOneImageIsRefusedAndTheOrderStays() {
        var product = withWhite("Giày chạy bộ Nhịp Run");
        var a = product.addImage(WHITE, image(null), POLICY, NOW);
        var b = product.addImage(WHITE, image(null), POLICY, NOW);
        var c = product.addImage(WHITE, image(null), POLICY, NOW);

        assertInvalidOrder(product, List.of(c.id(), a.id()), "missing", b.id());
        assertThat(product.variant(WHITE).images()).containsExactly(a, b, c);
    }

    @Test
    void IMG06_aListWithAnImageOfAnotherColourwayIsRefused() {
        var product = withWhite("Giày chạy bộ Nhịp Run");
        var a = product.addImage(WHITE, image(null), POLICY, NOW);
        var b = product.addImage(WHITE, image(null), POLICY, NOW);
        var stranger = new ImageId(UUID.randomUUID());

        assertInvalidOrder(product, List.of(b.id(), a.id(), stranger), "unknown", stranger);
        assertThat(product.variant(WHITE).images()).containsExactly(a, b);
    }

    @Test
    void IMG06_anImageNamedTwiceIsRefusedEvenWhenTheCountIsRight() {
        var product = withWhite("Giày chạy bộ Nhịp Run");
        var a = product.addImage(WHITE, image(null), POLICY, NOW);
        var b = product.addImage(WHITE, image(null), POLICY, NOW);
        var c = product.addImage(WHITE, image(null), POLICY, NOW);

        assertInvalidOrder(product, List.of(c.id(), a.id(), c.id()), "duplicates", c.id());
        assertThat(product.variant(WHITE).images()).containsExactly(a, b, c);
    }

    private static void assertInvalidOrder(Product product, List<ImageId> order, String detail, ImageId named) {
        assertThatThrownBy(() -> product.reorderImages(WHITE, order, NOW.plus(Duration.ofMinutes(5))))
                .isInstanceOfSatisfying(CatalogRuleViolationException.class, e -> {
                    assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.INVALID_IMAGE_ORDER);
                    assertThat(e.arguments())
                            .containsEntry(detail, List.of(named.value().toString()));
                });
        assertThat(product.updatedAt()).isEqualTo(NOW);
    }

    private static Product withWhite(String name) {
        var product = Product.draft(new ProductId(UUID.randomUUID()), details("nhip-run", name), POLICY, NOW);
        product.addVariant(variantId(), white(WHITE.value()), NOW);
        return product;
    }

    private static NewImage image(@Nullable String alt) {
        var id = new ImageId(UUID.randomUUID());
        return new NewImage(id, ImageType.PNG, "products/p/" + id.value() + ".png", alt);
    }
}
