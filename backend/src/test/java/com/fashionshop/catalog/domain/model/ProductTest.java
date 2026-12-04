package com.fashionshop.catalog.domain.model;

import static com.fashionshop.catalog.domain.CatalogFixtures.NOW;
import static com.fashionshop.catalog.domain.CatalogFixtures.POLICY;
import static com.fashionshop.catalog.domain.CatalogFixtures.black;
import static com.fashionshop.catalog.domain.CatalogFixtures.details;
import static com.fashionshop.catalog.domain.CatalogFixtures.draft;
import static com.fashionshop.catalog.domain.CatalogFixtures.size;
import static com.fashionshop.catalog.domain.CatalogFixtures.skuId;
import static com.fashionshop.catalog.domain.CatalogFixtures.variantId;
import static com.fashionshop.catalog.domain.CatalogFixtures.white;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.fashionshop.catalog.domain.CatalogFixtures;
import com.fashionshop.catalog.domain.exception.CatalogErrorCode;
import com.fashionshop.catalog.domain.exception.CatalogItemNotFoundException;
import com.fashionshop.catalog.domain.exception.CatalogRuleViolationException;
import com.fashionshop.catalog.domain.exception.IdentifierTakenException;
import com.fashionshop.catalog.domain.valueobject.NewVariant;
import com.fashionshop.catalog.domain.valueobject.ProductDetails;
import com.fashionshop.catalog.domain.valueobject.ProductId;
import com.fashionshop.catalog.domain.valueobject.SizeLabel;
import com.fashionshop.catalog.domain.valueobject.SkuSpec;
import com.fashionshop.catalog.domain.valueobject.Slug;
import com.fashionshop.catalog.domain.valueobject.VariantCode;
import com.fashionshop.catalog.domain.valueobject.VariantPrice;
import com.fashionshop.shared.domain.Money;
import com.fashionshop.shared.domain.StaleVersionException;
import java.lang.reflect.Field;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProductTest {

    private static final VariantCode WHITE = new VariantCode("RN1024-WHT");

    @Test
    void US22_newProductStartsAsDraftWithoutColourways() {
        var product = draft();

        assertThat(product.status()).isEqualTo(ProductStatus.DRAFT);
        assertThat(product.variants()).isEmpty();
        assertThat(product.version()).isZero();
        assertThat(product.createdAt()).isEqualTo(NOW);
        assertThat(product.sport()).contains("Chạy bộ");
    }

    @Test
    void textIsTrimmedAndBlankSportMeansNone() {
        var details = new ProductDetails(
                new Slug("nhip-bag"),
                "  Túi  ",
                "",
                "",
                "",
                CatalogFixtures.RUNNING_SHOES,
                Gender.UNISEX,
                "  ",
                2,
                true);

        assertThat(details.name()).isEqualTo("Túi");
        assertThat(details.sport()).isNull();
    }

    @Test
    void BR10_productLimitMustStayWithinThePolicy() {
        var id = new ProductId(UUID.randomUUID());
        var tooMany = withLimit(6);
        var none = withLimit(0);

        assertThatThrownBy(() -> Product.draft(id, tooMany, POLICY, NOW))
                .isInstanceOfSatisfying(
                        CatalogRuleViolationException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.QUANTITY_LIMIT_OUT_OF_RANGE));
        assertThatThrownBy(() -> Product.draft(id, none, POLICY, NOW))
                .isInstanceOf(CatalogRuleViolationException.class);
        assertThat(Product.draft(id, withLimit(1), POLICY, NOW).maxQuantityPerOrder())
                .isEqualTo(1);
    }

    @Test
    void draftCanChangeItsSlug() {
        var product = draft();

        product.updateDetails(details("nhip-run-2"), POLICY, NOW.plusSeconds(60));

        assertThat(product.slug()).isEqualTo(new Slug("nhip-run-2"));
        assertThat(product.updatedAt()).isEqualTo(NOW.plusSeconds(60));
    }

    @Test
    void publishedProductKeepsItsSlugSoSharedLinksStillWork() throws Exception {
        var product = draft();
        setStatus(product, ProductStatus.ACTIVE); // publish arrives in slice 2b
        var renamed = details("another-slug");

        assertThatThrownBy(() -> product.updateDetails(renamed, POLICY, NOW))
                .isInstanceOfSatisfying(
                        CatalogRuleViolationException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.SLUG_LOCKED));
        assertThat(product.slug()).isEqualTo(new Slug("nhip-run"));
    }

    @Test
    void addVariantKeepsDisplayOrder() {
        var product = draft();

        product.addVariant(variantId(), white("RN1024-WHT"), NOW);
        product.addVariant(variantId(), black("RN1024-BLK"), NOW);

        assertThat(product.variants())
                .extracting(v -> v.code().value(), Variant::sortOrder)
                .containsExactly(tuple("RN1024-WHT", 0), tuple("RN1024-BLK", 1));
    }

    @Test
    void colourNameIsUniqueWithinAProductIgnoringCase() {
        var product = draft();
        product.addVariant(variantId(), white("RN1024-WHT"), NOW);
        var sameColour = new NewVariant(
                new VariantCode("RN1024-WH2"), "trắng", ColorFamily.WHITE, VariantPrice.listOnly(Money.of(1)));

        assertThatThrownBy(() -> product.addVariant(variantId(), sameColour, NOW))
                .isInstanceOfSatisfying(
                        IdentifierTakenException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.DUPLICATE_COLOR));
        assertThat(product.variants()).hasSize(1);
    }

    @Test
    void variantCodeIsUniqueWithinAProduct() {
        var product = draft();
        product.addVariant(variantId(), white("RN1024-WHT"), NOW);

        assertThatThrownBy(() -> product.addVariant(variantId(), black("RN1024-WHT"), NOW))
                .isInstanceOfSatisfying(
                        IdentifierTakenException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.VARIANT_CODE_TAKEN));
    }

    @Test
    void renamingAColourwayToItsOwnNameIsAllowedButNotToAnothers() {
        var product = draft();
        product.addVariant(variantId(), white("RN1024-WHT"), NOW);
        product.addVariant(variantId(), black("RN1024-BLK"), NOW);

        product.changeVariant(WHITE, " Trắng ", ColorFamily.BEIGE, NOW);

        assertThat(product.variant(WHITE).colorFamily()).isEqualTo(ColorFamily.BEIGE);
        assertThatThrownBy(() -> product.changeVariant(WHITE, "Đen", ColorFamily.BLACK, NOW))
                .isInstanceOf(IdentifierTakenException.class);
        assertThat(product.variant(WHITE).colorName()).isEqualTo("Trắng");
    }

    @Test
    void unknownColourwayIsNotFound() {
        var product = draft();
        var missing = new VariantCode("NOPE");

        assertThatThrownBy(() -> product.changePrice(missing, VariantPrice.listOnly(Money.of(1)), NOW))
                .isInstanceOfSatisfying(
                        CatalogItemNotFoundException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.VARIANT_NOT_FOUND));
    }

    @Test
    void BR02_changePriceReplacesTheWholePrice() {
        var product = draft();
        product.addVariant(variantId(), white("RN1024-WHT"), NOW);
        var later = NOW.plus(Duration.ofHours(1));
        var sale = new VariantPrice(Money.of(2_900_000), Money.of(2_030_000), null, null);

        product.changePrice(WHITE, sale, later);

        assertThat(product.variant(WHITE).price().currentPrice(later)).isEqualTo(Money.of(2_030_000));
        assertThat(product.variant(WHITE).updatedAt()).isEqualTo(later);
        assertThat(product.updatedAt()).isEqualTo(later);
    }

    @Test
    void addSkuBuildsTheCodeAndSortsBySizeOrder() {
        var product = draft();
        product.addVariant(variantId(), white("RN1024-WHT"), NOW);

        product.addSku(WHITE, skuId(), size("43", 43), NOW);
        product.addSku(WHITE, skuId(), size("42", 42), NOW);

        assertThat(product.variant(WHITE).skus())
                .extracting(Sku::code)
                .containsExactly("RN1024-WHT-42", "RN1024-WHT-43");
    }

    @Test
    void sizeIsUniqueWithinAColourway() {
        var product = draft();
        product.addVariant(variantId(), white("RN1024-WHT"), NOW);
        product.addSku(WHITE, skuId(), size("42", 42), NOW);

        assertThatThrownBy(() -> product.addSku(WHITE, skuId(), size("42", 42), NOW))
                .isInstanceOfSatisfying(
                        IdentifierTakenException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.DUPLICATE_SIZE));
        assertThat(product.variant(WHITE).skus()).hasSize(1);
    }

    @Test
    void gtinIsUniqueAcrossTheProductsSizes() {
        var product = draft();
        product.addVariant(variantId(), white("RN1024-WHT"), NOW);
        product.addVariant(variantId(), black("RN1024-BLK"), NOW);
        product.addSku(WHITE, skuId(), new SkuSpec(new SizeLabel("42"), 42, "8935000000017"), NOW);
        var sameBarcode = new SkuSpec(new SizeLabel("42"), 42, "8935000000017");
        var black = new VariantCode("RN1024-BLK");

        assertThatThrownBy(() -> product.addSku(black, skuId(), sameBarcode, NOW))
                .isInstanceOfSatisfying(
                        IdentifierTakenException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.GTIN_TAKEN));
    }

    @Test
    void draftCanRemoveASize() {
        var product = draft();
        product.addVariant(variantId(), white("RN1024-WHT"), NOW);
        product.addSku(WHITE, skuId(), size("42", 42), NOW);

        product.removeSku(WHITE, "RN1024-WHT-42", NOW);

        assertThat(product.variant(WHITE).skus()).isEmpty();
        assertThatThrownBy(() -> product.removeSku(WHITE, "RN1024-WHT-42", NOW))
                .isInstanceOfSatisfying(
                        CatalogItemNotFoundException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.SKU_NOT_FOUND));
    }

    @Test
    void publishedProductKeepsItsSizesBecauseStockAndOrdersPointAtThem() throws Exception {
        var product = draft();
        product.addVariant(variantId(), white("RN1024-WHT"), NOW);
        product.addSku(WHITE, skuId(), size("42", 42), NOW);
        setStatus(product, ProductStatus.ACTIVE);

        assertThatThrownBy(() -> product.removeSku(WHITE, "RN1024-WHT-42", NOW))
                .isInstanceOfSatisfying(
                        CatalogRuleViolationException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.SKU_NOT_REMOVABLE));
        assertThat(product.variant(WHITE).skus()).hasSize(1);
    }

    @Test
    void returnedCollectionsCannotChangeTheAggregate() {
        var product = draft();
        product.addVariant(variantId(), white("RN1024-WHT"), NOW);

        assertThatThrownBy(() -> product.variants().clear()).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> product.variant(WHITE).skus().clear())
                .isInstanceOf(UnsupportedOperationException.class);
        assertThat(product.variants()).hasSize(1);
    }

    @Test
    void staleVersionIsRejected() {
        var product = draft();

        product.ensureVersion(0);
        assertThatThrownBy(() -> product.ensureVersion(3))
                .isInstanceOfSatisfying(
                        StaleVersionException.class,
                        e -> assertThat(e.arguments())
                                .containsEntry("expectedVersion", 3L)
                                .containsEntry("currentVersion", 0L));
    }

    @Test
    void groupCategoryCannotHoldProducts() {
        var group = CatalogFixtures.category(null, "giay", "Giày");
        var type = CatalogFixtures.runningShoes();

        type.ensureCanHoldProducts();
        assertThatThrownBy(group::ensureCanHoldProducts)
                .isInstanceOfSatisfying(
                        CatalogRuleViolationException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.CATEGORY_NOT_LEAF));
    }

    private static ProductDetails withLimit(int limit) {
        var d = details("nhip-run");
        return new ProductDetails(
                d.slug(),
                d.name(),
                d.description(),
                d.material(),
                d.care(),
                d.categoryId(),
                d.gender(),
                d.sport(),
                limit,
                d.excludedFromPromotions());
    }

    /** Stand-in for publish/archive until slice 2b adds them; status has no setter on purpose. */
    private static void setStatus(Product product, ProductStatus status) throws ReflectiveOperationException {
        Field field = Product.class.getDeclaredField("status");
        field.setAccessible(true);
        field.set(product, status);
    }
}
