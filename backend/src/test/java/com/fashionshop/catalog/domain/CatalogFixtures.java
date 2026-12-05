package com.fashionshop.catalog.domain;

import com.fashionshop.catalog.domain.model.Category;
import com.fashionshop.catalog.domain.model.ColorFamily;
import com.fashionshop.catalog.domain.model.Gender;
import com.fashionshop.catalog.domain.model.Product;
import com.fashionshop.catalog.domain.valueobject.CatalogPolicy;
import com.fashionshop.catalog.domain.valueobject.CategoryId;
import com.fashionshop.catalog.domain.valueobject.CategoryPath;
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
