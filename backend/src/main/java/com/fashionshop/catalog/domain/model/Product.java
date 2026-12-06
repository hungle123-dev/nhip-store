package com.fashionshop.catalog.domain.model;

import com.fashionshop.catalog.domain.exception.CatalogErrorCode;
import com.fashionshop.catalog.domain.exception.CatalogItemNotFoundException;
import com.fashionshop.catalog.domain.exception.CatalogRuleViolationException;
import com.fashionshop.catalog.domain.exception.IdentifierTakenException;
import com.fashionshop.catalog.domain.valueobject.CatalogPolicy;
import com.fashionshop.catalog.domain.valueobject.CategoryId;
import com.fashionshop.catalog.domain.valueobject.ImageId;
import com.fashionshop.catalog.domain.valueobject.NewImage;
import com.fashionshop.catalog.domain.valueobject.NewVariant;
import com.fashionshop.catalog.domain.valueobject.ProductDetails;
import com.fashionshop.catalog.domain.valueobject.ProductId;
import com.fashionshop.catalog.domain.valueobject.SkuSpec;
import com.fashionshop.catalog.domain.valueobject.Slug;
import com.fashionshop.catalog.domain.valueobject.VariantCode;
import com.fashionshop.catalog.domain.valueobject.VariantId;
import com.fashionshop.catalog.domain.valueobject.VariantPrice;
import com.fashionshop.shared.domain.SkuId;
import com.fashionshop.shared.domain.StaleVersionException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/**
 * Aggregate root of the catalog: a product with its colourways and sizes (ADR-0003, lesson G3.09 4).
 * Plain Java: how it is stored is the persistence adapter's business (lesson G3.07 8.4).
 *
 * <p>Every change goes through a method of this class, which keeps the rules that span the whole cluster
 * (unique colour per product, unique size per colourway, BR-02 prices, BR-10 limits). Each method ends with
 * {@link #touch(Instant)}: {@code updatedAt} is the time of the last change anywhere in the product, and
 * {@code version} counts those changes for optimistic locking (lesson G4.07 5).
 */
public final class Product {

    private final ProductId id;
    private ProductDetails details;
    private ProductStatus status;
    private @Nullable Instant firstPublishedAt;
    private final Instant createdAt;
    private Instant updatedAt;
    private final long version;
    private final List<Variant> variants;

    private Product(
            ProductId id,
            ProductDetails details,
            ProductStatus status,
            @Nullable Instant firstPublishedAt,
            Instant createdAt,
            Instant updatedAt,
            long version,
            List<Variant> variants) {
        if ((status == ProductStatus.DRAFT) != (firstPublishedAt == null)) {
            throw new IllegalArgumentException(
                    "A product has a first publishing time exactly when it is not a draft, got " + status);
        }
        this.id = id;
        this.details = details;
        this.status = status;
        this.firstPublishedAt = firstPublishedAt;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.version = version;
        this.variants = new ArrayList<>(variants);
        this.variants.sort(Comparator.comparingInt(Variant::sortOrder));
    }

    /** Factory: a new product always starts as a draft, invisible in the shop until published (US-22). */
    public static Product draft(ProductId id, ProductDetails details, CatalogPolicy policy, Instant now) {
        checkQuantityLimit(details.maxQuantityPerOrder(), policy);
        return new Product(id, details, ProductStatus.DRAFT, null, now, now, 0, List.of());
    }

    /**
     * Rebuilds a stored product exactly as it was. For repository adapters only (ArchitectureTest checks
     * that): it skips the rules of {@link #draft} because stored data already passed them.
     */
    @SuppressWarnings("checkstyle:ParameterNumber")
    public static Product restore(
            ProductId id,
            ProductDetails details,
            ProductStatus status,
            @Nullable Instant firstPublishedAt,
            Instant createdAt,
            Instant updatedAt,
            long version,
            List<Variant> variants) {
        return new Product(id, details, status, firstPublishedAt, createdAt, updatedAt, version, variants);
    }

    public void updateDetails(ProductDetails details, CatalogPolicy policy, Instant now) {
        checkQuantityLimit(details.maxQuantityPerOrder(), policy);
        if (status != ProductStatus.DRAFT && !this.details.slug().equals(details.slug())) {
            throw new CatalogRuleViolationException(
                    CatalogErrorCode.SLUG_LOCKED,
                    "Chỉ đổi được đường dẫn khi sản phẩm còn là nháp, để link đã chia sẻ không bị hỏng.",
                    Map.of("slug", this.details.slug().value()));
        }
        apply(details, now);
    }

    public Variant addVariant(VariantId variantId, NewVariant spec, Instant now) {
        if (variants.stream().anyMatch(v -> v.code().equals(spec.code()))) {
            throw IdentifierTakenException.variantCode(spec.code());
        }
        ensureColorIsFree(spec.colorName(), null);
        var variant = Variant.create(variantId, spec, variants.size(), now);
        variants.add(variant);
        touch(now);
        return variant;
    }

    public void changeVariant(VariantCode code, String colorName, ColorFamily colorFamily, Instant now) {
        var variant = variant(code);
        var newName = colorName.strip();
        ensureColorIsFree(newName, variant);
        variant.rename(newName, colorFamily, now);
        touch(now);
    }

    public void changePrice(VariantCode code, VariantPrice price, Instant now) {
        variant(code).reprice(price, now);
        touch(now);
    }

    public Sku addSku(VariantCode code, SkuId skuId, SkuSpec spec, Instant now) {
        var gtin = spec.gtin();
        if (gtin != null && variants.stream().anyMatch(v -> v.hasGtin(gtin))) {
            throw IdentifierTakenException.gtin(gtin);
        }
        var sku = variant(code).addSku(skuId, spec, now);
        touch(now);
        return sku;
    }

    /**
     * IMG-01, IMG-04, IMG-05: adds a photo at the end of a colourway. With no alt text given, the image is
     * described by what it shows, "product – colour", which a screen reader can use (NFR-08).
     */
    public ProductImage addImage(VariantCode code, NewImage image, CatalogPolicy policy, Instant now) {
        var variant = variant(code);
        var alt = image.alt() != null ? image.alt() : defaultAlt(variant);
        var added = variant.addImage(image, alt, policy.maxImagesPerVariant(), now);
        touch(now);
        return added;
    }

    /**
     * IMG-06, IMG-07: the first image becomes the main one, the second the hover one. Sending the current
     * order again is not a change, so the version stays where it is (PUT is idempotent, lesson G4.01 4).
     */
    public void reorderImages(VariantCode code, List<ImageId> order, Instant now) {
        if (variant(code).reorderImages(order, now)) {
            touch(now);
        }
    }

    /**
     * IMG-08: while the product is on sale, each colourway keeps at least ⚙3 images, the same floor CAT-20 checks
     * when publishing; an invariant holds for the whole time in a state, not only on the way in (lesson G3.09
     * 4.1). A draft or archived product may go down to none.
     *
     * @return the removed image, so the caller can discard its file once the change is committed
     */
    public ProductImage removeImage(VariantCode code, ImageId imageId, CatalogPolicy policy, Instant now) {
        var minToKeep = status == ProductStatus.ACTIVE ? policy.minImagesPerVariant() : 0;
        var removed = variant(code).removeImage(imageId, minToKeep, now);
        touch(now);
        return removed;
    }

    /**
     * Removing a size is only safe while the product is a draft: once sold, a size has stock and order
     * history that point at it.
     */
    public void removeSku(VariantCode code, String skuCode, Instant now) {
        if (status != ProductStatus.DRAFT) {
            throw new CatalogRuleViolationException(
                    CatalogErrorCode.SKU_NOT_REMOVABLE,
                    "Chỉ xóa được size khi sản phẩm còn là nháp.",
                    Map.of("sku", skuCode, "status", status.name()));
        }
        variant(code).removeSku(skuCode, now);
        touch(now);
    }

    /**
     * CAT-19, CAT-20: puts a draft or archived product on sale. The status is checked first, so publishing a
     * product already on sale says so (CAT-22) rather than listing gaps. Then every gap is collected into one
     * error, so the admin fixes them all in one go instead of one per attempt.
     *
     * <p>The first publishing time is kept when an archived product comes back: "newest" (BRW-07) means new to
     * the shop, and an old product must not jump to the top of the list.
     */
    public void publish(CatalogPolicy policy, Instant now) {
        var next = StatusChange.PUBLISH.from(status);
        ensurePublishable(policy.minImagesPerVariant());
        status = next;
        if (firstPublishedAt == null) {
            firstPublishedAt = now;
        }
        touch(now);
    }

    /**
     * CAT-21: takes a product off sale without deleting it: orders still point at it, and it can come back
     * with {@link #publish}. Its first publishing time stays.
     */
    public void archive(Instant now) {
        status = StatusChange.ARCHIVE.from(status);
        touch(now);
    }

    /**
     * The admin edited the version they last saw; reject the change if someone saved in between
     * (lesson G4.07 5.4). The database check at flush still catches two saves racing past this line.
     */
    public void ensureVersion(long expected) {
        if (version() != expected) {
            throw new StaleVersionException("product", expected, version());
        }
    }

    public ProductId id() {
        return id;
    }

    public ProductDetails details() {
        return details;
    }

    public Slug slug() {
        return details.slug();
    }

    public String name() {
        return details.name();
    }

    public CategoryId categoryId() {
        return details.categoryId();
    }

    public Optional<String> sport() {
        return Optional.ofNullable(details.sport());
    }

    public int maxQuantityPerOrder() {
        return details.maxQuantityPerOrder();
    }

    public ProductStatus status() {
        return status;
    }

    /** When the product first went on sale; empty while it is a draft. */
    public Optional<Instant> firstPublishedAt() {
        return Optional.ofNullable(firstPublishedAt);
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }

    /** How many times the stored product has changed; the admin sends it back in {@code If-Match}. */
    public long version() {
        return version;
    }

    /** Colourways in display order. A copy: changes go through the product (lesson G3.09 4.5). */
    public List<Variant> variants() {
        return List.copyOf(variants);
    }

    public Variant variant(VariantCode code) {
        return variants.stream()
                .filter(v -> v.code().equals(code))
                .findFirst()
                .orElseThrow(() -> CatalogItemNotFoundException.variant(code));
    }

    private void apply(ProductDetails newDetails, Instant now) {
        this.details = newDetails;
        touch(now);
    }

    /** A change anywhere in the product is a change of the product (its version moves with it). */
    private void touch(Instant now) {
        this.updatedAt = now;
    }

    private void ensurePublishable(int minImages) {
        var productGaps = new ArrayList<String>();
        if (details.description().isEmpty()) {
            productGaps.add(PublishingGap.NO_DESCRIPTION.name());
        }
        if (variants.isEmpty()) {
            productGaps.add(PublishingGap.NO_COLOURWAY.name());
        }
        var variantGaps = new LinkedHashMap<String, List<String>>();
        for (var variant : variants) {
            var gaps = new ArrayList<String>();
            if (variant.skus().isEmpty()) {
                gaps.add(PublishingGap.NO_SIZE.name());
            }
            if (variant.images().size() < minImages) {
                gaps.add(PublishingGap.NOT_ENOUGH_IMAGES.name());
            }
            if (!gaps.isEmpty()) {
                variantGaps.put(variant.code().value(), List.copyOf(gaps));
            }
        }
        if (!productGaps.isEmpty() || !variantGaps.isEmpty()) {
            throw new CatalogRuleViolationException(
                    CatalogErrorCode.NOT_PUBLISHABLE,
                    "Sản phẩm chưa đủ điều kiện đăng bán.",
                    Map.of(
                            "product", List.copyOf(productGaps),
                            "variants", Collections.unmodifiableMap(variantGaps),
                            "minImages", minImages));
        }
    }

    private String defaultAlt(Variant variant) {
        var alt = details.name() + " – " + variant.colorName();
        return alt.length() <= ProductImage.MAX_ALT_LENGTH
                ? alt
                : alt.substring(0, ProductImage.MAX_ALT_LENGTH).strip();
    }

    private void ensureColorIsFree(String colorName, @Nullable Variant except) {
        if (variants.stream().anyMatch(v -> v != except && v.hasColorName(colorName))) {
            throw new IdentifierTakenException(
                    CatalogErrorCode.DUPLICATE_COLOR, "Sản phẩm đã có phối màu " + colorName + ".", colorName);
        }
    }

    private static void checkQuantityLimit(int maxQuantityPerOrder, CatalogPolicy policy) {
        if (maxQuantityPerOrder < 1 || maxQuantityPerOrder > policy.maxQuantityPerOrder()) {
            throw new CatalogRuleViolationException(
                    CatalogErrorCode.QUANTITY_LIMIT_OUT_OF_RANGE,
                    "Số lượng tối đa mỗi lần mua phải từ 1 đến " + policy.maxQuantityPerOrder() + ".",
                    Map.of("max", policy.maxQuantityPerOrder(), "value", maxQuantityPerOrder));
        }
    }
}
