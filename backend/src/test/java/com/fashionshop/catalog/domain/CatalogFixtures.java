package com.fashionshop.catalog.domain;

import com.fashionshop.catalog.domain.model.Category;
import com.fashionshop.catalog.domain.model.ColorFamily;
import com.fashionshop.catalog.domain.model.Gender;
import com.fashionshop.catalog.domain.model.Product;
import com.fashionshop.catalog.domain.model.ProductStatus;
import com.fashionshop.catalog.domain.valueobject.CatalogPolicy;
import com.fashionshop.catalog.domain.valueobject.CategoryId;
import com.fashionshop.catalog.domain.valueobject.CategoryPath;
import com.fashionshop.catalog.domain.valueobject.ImageId;
import com.fashionshop.catalog.domain.valueobject.ImageType;
import com.fashionshop.catalog.domain.valueobject.NewImage;
import com.fashionshop.catalog.domain.valueobject.NewVariant;
import com.fashionshop.catalog.domain.valueobject.ProductDetails;
import com.fashionshop.catalog.domain.valueobject.ProductId;
import com.fashionshop.catalog.domain.valueobject.SizeLabel;
import com.fashionshop.catalog.domain.valueobject.SkuSpec;
import com.fashionshop.catalog.domain.valueobject.Slug;
import com.fashionshop.catalog.domain.valueobject.VariantCode;
import com.fashionshop.catalog.domain.valueobject.VariantId;
import com.fashionshop.catalog.domain.valueobject.VariantPrice;
import com.fashionshop.shared.domain.Money;
import com.fashionshop.shared.domain.SkuId;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Valid building blocks for catalog tests; each test changes only what it is about. */
public final class CatalogFixtures {

    public static final Instant NOW = Instant.parse("2026-12-04T03:00:00Z");
    public static final CatalogPolicy POLICY = new CatalogPolicy(5, 3, 8);
    public static final CategoryId RUNNING_SHOES =
            new CategoryId(UUID.fromString("0193a000-0000-7000-8000-000000000101"));

    private CatalogFixtures() {}

    public static ProductDetails details(String slug) {
        return details(slug, "Giày chạy bộ Nhịp Run");
    }

    public static ProductDetails details(String slug, String name) {
        return new ProductDetails(
                new Slug(slug),
                name,
                "Đệm êm cho chạy dài.",
                "Vải lưới tái chế",
                "Giặt tay",
                RUNNING_SHOES,
                Gender.UNISEX,
                "Chạy bộ",
                5,
                false);
    }

    public static Product draft() {
        return Product.draft(new ProductId(UUID.randomUUID()), details("nhip-run"), POLICY, NOW);
    }

    /** A draft with everything CAT-20 asks for: a description, and one colourway with a size and 3 images. */
    public static Product publishableDraft() {
        var product = draft();
        var white = new VariantCode("RN1024-WHT");
        product.addVariant(variantId(), white(white.value()), NOW);
        product.addSku(white, skuId(), size("42", 42), NOW);
        for (int i = 0; i < POLICY.minImagesPerVariant(); i++) {
            var id = new ImageId(UUID.randomUUID());
            product.addImage(
                    white, new NewImage(id, ImageType.PNG, "products/p/" + id.value() + ".png", null), POLICY, NOW);
        }
        return product;
    }

    /**
     * The same product as stored in {@code status}, skipping the transitions this test is not about. A product
     * that has left DRAFT carries its first publishing time.
     */
    public static Product as(Product product, ProductStatus status, @Nullable Instant firstPublishedAt) {
        return Product.restore(
                product.id(),
                product.details(),
                status,
                firstPublishedAt,
                product.createdAt(),
                product.updatedAt(),
                product.version(),
                product.variants());
    }

    public static NewVariant white(String code) {
        return new NewVariant(
                new VariantCode(code), "Trắng", ColorFamily.WHITE, VariantPrice.listOnly(Money.of(2_900_000)));
    }

    public static NewVariant black(String code) {
        return new NewVariant(
                new VariantCode(code), "Đen", ColorFamily.BLACK, VariantPrice.listOnly(Money.of(2_900_000)));
    }

    public static VariantId variantId() {
        return new VariantId(UUID.randomUUID());
    }

    public static SkuId skuId() {
        return new SkuId(UUID.randomUUID());
    }

    public static SkuSpec size(String label, int order) {
        return new SkuSpec(new SizeLabel(label), order, null);
    }

    public static Category category(@Nullable CategoryId parentId, String path, String name) {
        return Category.restore(new CategoryId(UUID.randomUUID()), parentId, new CategoryPath(path), name, 1);
    }

    public static Category runningShoes() {
        return category(new CategoryId(UUID.randomUUID()), "giay/chay-bo", "Chạy bộ");
    }
}
