package com.fashionshop.catalog.domain.model;

import com.fashionshop.catalog.domain.exception.CatalogErrorCode;
import com.fashionshop.catalog.domain.exception.CatalogItemNotFoundException;
import com.fashionshop.catalog.domain.exception.CatalogRuleViolationException;
import com.fashionshop.catalog.domain.exception.IdentifierTakenException;
import com.fashionshop.catalog.domain.valueobject.ImageId;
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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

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

    /**
     * IMG-06: puts the images in the order given. The list must name every image of this colourway exactly
     * once; otherwise nothing moves, and the error says which IDs are missing, unknown or repeated.
     *
     * @return whether the order changed; sending the current order again changes nothing
     */
    boolean reorderImages(List<ImageId> order, Instant now) {
        var current = images.stream().map(ProductImage::id).toList();
        if (order.equals(current)) {
            return false;
        }
        var seen = new HashSet<ImageId>();
        var duplicates = order.stream().filter(id -> !seen.add(id)).distinct().toList();
        var unknown =
                order.stream().filter(id -> !current.contains(id)).distinct().toList();
        var missing = current.stream().filter(id -> !seen.contains(id)).toList();
        if (!duplicates.isEmpty() || !unknown.isEmpty() || !missing.isEmpty()) {
            throw new CatalogRuleViolationException(
                    CatalogErrorCode.INVALID_IMAGE_ORDER,
                    "Thứ tự mới phải gồm mỗi ảnh của phối màu " + code + " đúng một lần.",
                    Map.of(
                            "variant", code.value(),
                            "missing", values(missing),
                            "unknown", values(unknown),
                            "duplicates", values(duplicates)));
        }
        var byId = images.stream().collect(Collectors.toMap(ProductImage::id, Function.identity()));
        images.clear();
        order.forEach(id -> images.add(byId.get(id)));
        this.updatedAt = now;
        return true;
    }

    private static List<String> values(List<ImageId> ids) {
        return ids.stream().map(id -> id.value().toString()).toList();
    }

    /**
     * IMG-08: takes an image out. The images after it move up one place, so removing the main image makes the
     * hover image the main one (IMG-07).
     *
     * @param minToKeep how many images must remain; 0 when the product is not on sale
     */
    ProductImage removeImage(ImageId imageId, int minToKeep, Instant now) {
        var image = images.stream()
                .filter(i -> i.id().equals(imageId))
                .findFirst()
                .orElseThrow(() -> CatalogItemNotFoundException.image(imageId));
        if (images.size() - 1 < minToKeep) {
            throw new CatalogRuleViolationException(
                    CatalogErrorCode.NOT_ENOUGH_IMAGES,
                    "Phối màu " + code + " của sản phẩm đang bán phải giữ ít nhất " + minToKeep + " ảnh.",
                    Map.of("variant", code.value(), "min", minToKeep, "current", images.size()));
        }
        images.remove(image);
        this.updatedAt = now;
        return image;
    }

    private Optional<Sku> findSku(String skuCode) {
        return skus.stream().filter(sku -> sku.code().equals(skuCode)).findFirst();
    }
}
