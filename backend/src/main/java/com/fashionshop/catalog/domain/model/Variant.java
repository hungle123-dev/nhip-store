package com.fashionshop.catalog.domain.model;

import com.fashionshop.catalog.domain.exception.CatalogErrorCode;
import com.fashionshop.catalog.domain.exception.CatalogItemNotFoundException;
import com.fashionshop.catalog.domain.exception.CatalogRuleViolationException;
import com.fashionshop.catalog.domain.exception.IdentifierTakenException;
import com.fashionshop.catalog.domain.valueobject.NewImage;
import com.fashionshop.catalog.domain.valueobject.NewVariant;
import com.fashionshop.catalog.domain.valueobject.SkuSpec;
import com.fashionshop.catalog.domain.valueobject.VariantCode;
import com.fashionshop.catalog.domain.valueobject.VariantId;
import com.fashionshop.catalog.domain.valueobject.VariantPrice;
import com.fashionshop.shared.domain.SkuId;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A colourway of a product: its own code, price, sizes and images (ADR-0003). Part of the
 * {@link Product} aggregate; every change goes through the product, so mutators are package-private
 * (lesson G3.09 4.5).
 */
public final class Variant {

    private static final Comparator<Sku> SIZE_ORDER = Comparator.comparingInt(Sku::sizeOrder)
            .thenComparing(sku -> sku.size().value());

    private final VariantId id;
    private final VariantCode code;
    private String colorName;
    private ColorFamily colorFamily;
    private VariantPrice price;
    private final int sortOrder;
    private final Instant createdAt;
    private Instant updatedAt;
    private final List<Sku> skus;
    private final List<ProductImage> images;

    @SuppressWarnings("checkstyle:ParameterNumber")
    private Variant(
            VariantId id,
            NewVariant spec,
            int sortOrder,
            Instant createdAt,
            Instant updatedAt,
            List<Sku> skus,
            List<ProductImage> images) {
        this.id = id;
        this.code = spec.code();
        this.colorName = spec.colorName();
        this.colorFamily = spec.colorFamily();
        this.price = spec.price();
        this.sortOrder = sortOrder;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.skus = new ArrayList<>(skus);
        this.skus.sort(SIZE_ORDER);
        this.images = new ArrayList<>(images);
    }

    static Variant create(VariantId id, NewVariant spec, int sortOrder, Instant now) {
        return new Variant(id, spec, sortOrder, now, now, List.of(), List.of());
    }

    /**
     * Rebuilds a stored colourway. For repository adapters only; new colourways go through
     * {@link Product#addVariant}.
     *
     * @param images in display order
     */
    @SuppressWarnings("checkstyle:ParameterNumber")
    public static Variant restore(
            VariantId id,
            NewVariant spec,
            int sortOrder,
            Instant createdAt,
            Instant updatedAt,
            List<Sku> skus,
            List<ProductImage> images) {
        return new Variant(id, spec, sortOrder, createdAt, updatedAt, skus, images);
    }

    public VariantId id() {
        return id;
    }

    public VariantCode code() {
        return code;
    }

    public String colorName() {
        return colorName;
    }

    public ColorFamily colorFamily() {
        return colorFamily;
    }

    public VariantPrice price() {
        return price;
    }

    public int sortOrder() {
        return sortOrder;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }

    /** Sizes in display order. A copy: adding or removing a size goes through {@link Product}. */
    public List<Sku> skus() {
        return List.copyOf(skus);
    }

    /** Images in display order: the first is the main image, the second the hover image (IMG-07). */
    public List<ProductImage> images() {
        return List.copyOf(images);
    }

    boolean hasColorName(String name) {
        return colorName.equalsIgnoreCase(name);
    }

    boolean hasGtin(String gtin) {
        return skus.stream().anyMatch(sku -> gtin.equals(sku.gtin()));
    }

    void rename(String newColorName, ColorFamily newColorFamily, Instant now) {
        this.colorName = newColorName;
        this.colorFamily = newColorFamily;
        this.updatedAt = now;
    }

    void reprice(VariantPrice newPrice, Instant now) {
        this.price = newPrice;
        this.updatedAt = now;
    }

    Sku addSku(SkuId skuId, SkuSpec spec, Instant now) {
        if (skus.stream().anyMatch(sku -> sku.size().equals(spec.size()))) {
            throw new IdentifierTakenException(
                    CatalogErrorCode.DUPLICATE_SIZE,
                    "Phối màu " + code + " đã có size " + spec.size() + ".",
                    spec.size().value());
        }
        var sku = Sku.create(skuId, code.skuCode(spec.size()), spec, now);
        skus.add(sku);
        skus.sort(SIZE_ORDER);
        this.updatedAt = now;
        return sku;
    }

    void removeSku(String skuCode, Instant now) {
        var sku = findSku(skuCode).orElseThrow(() -> CatalogItemNotFoundException.sku(skuCode));
        skus.remove(sku);
        this.updatedAt = now;
    }

    /** IMG-01, IMG-04: a new image goes last; a full colourway takes no more. */
    ProductImage addImage(NewImage image, String alt, int maxImages, Instant now) {
        if (images.size() >= maxImages) {
            throw new CatalogRuleViolationException(
                    CatalogErrorCode.TOO_MANY_IMAGES,
                    "Phối màu " + code + " đã có đủ " + maxImages + " ảnh.",
                    Map.of("variant", code.value(), "max", maxImages));
        }
        var added = ProductImage.create(image, alt, now);
        images.add(added);
        this.updatedAt = now;
        return added;
    }

    private Optional<Sku> findSku(String skuCode) {
        return skus.stream().filter(sku -> sku.code().equals(skuCode)).findFirst();
    }
}
