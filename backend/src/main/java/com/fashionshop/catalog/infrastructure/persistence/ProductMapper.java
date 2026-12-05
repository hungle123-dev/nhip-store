package com.fashionshop.catalog.infrastructure.persistence;

import com.fashionshop.catalog.domain.model.Product;
import com.fashionshop.catalog.domain.model.ProductImage;
import com.fashionshop.catalog.domain.model.Sku;
import com.fashionshop.catalog.domain.model.Variant;
import com.fashionshop.catalog.domain.valueobject.CategoryId;
import com.fashionshop.catalog.domain.valueobject.ImageId;
import com.fashionshop.catalog.domain.valueobject.ImageType;
import com.fashionshop.catalog.domain.valueobject.NewVariant;
import com.fashionshop.catalog.domain.valueobject.ProductDetails;
import com.fashionshop.catalog.domain.valueobject.ProductId;
import com.fashionshop.catalog.domain.valueobject.SizeLabel;
import com.fashionshop.catalog.domain.valueobject.SkuSpec;
import com.fashionshop.catalog.domain.valueobject.Slug;
import com.fashionshop.catalog.domain.valueobject.VariantCode;
import com.fashionshop.catalog.domain.valueobject.VariantId;
import com.fashionshop.catalog.domain.valueobject.VariantPrice;
import com.fashionshop.shared.domain.SkuId;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * Copies between the domain aggregate and its table rows, in both directions (lesson G3.07 8.4). Writing
 * updates the rows already loaded in place, matched by ID, so Hibernate only issues SQL for what changed.
 */
@Component
class ProductMapper {

    Product toDomain(ProductJpaEntity e) {
        var details = new ProductDetails(
                new Slug(e.getSlug()),
                e.getName(),
                e.getDescription(),
                e.getMaterial(),
                e.getCare(),
                new CategoryId(e.getCategoryId()),
                e.getGender(),
                e.getSport(),
                e.getMaxQuantityPerOrder(),
                e.isExcludedFromPromotions());
        var variants = e.getVariants().stream().map(ProductMapper::variant).toList();
        return Product.restore(
                new ProductId(e.getId()),
                details,
                e.getStatus(),
                e.getFirstPublishedAt(),
                e.getCreatedAt(),
                e.getUpdatedAt(),
                e.currentVersion(),
                variants);
    }

    private static Variant variant(VariantJpaEntity e) {
        var price = new VariantPrice(e.getListPrice(), e.getSalePrice(), e.getSaleStartsAt(), e.getSaleEndsAt());
        var spec = new NewVariant(new VariantCode(e.getCode()), e.getColorName(), e.getColorFamily(), price);
        var skus = e.getSkus().stream().map(ProductMapper::sku).toList();
        var images = e.getImages().stream().map(ProductMapper::image).toList();
        return Variant.restore(
                new VariantId(e.getId()), spec, e.getSortOrder(), e.getCreatedAt(), e.getUpdatedAt(), skus, images);
    }

    private static ProductImage image(ProductImageJpaEntity e) {
        return ProductImage.restore(
                new ImageId(e.getId()), imageType(e.getMediaType()), e.getStorageKey(), e.getAlt(), e.getCreatedAt());
    }

    private static ImageType imageType(String mediaType) {
        return Arrays.stream(ImageType.values())
                .filter(type -> type.mediaType().equals(mediaType))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Unknown stored media type " + mediaType));
    }

    private static Sku sku(SkuJpaEntity e) {
        var spec = new SkuSpec(new SizeLabel(e.getSizeLabel()), e.getSizeOrder(), e.getGtin());
        return Sku.restore(new SkuId(e.getId()), e.getCode(), spec, e.getCreatedAt(), e.getUpdatedAt());
    }

    /** Writes the product's state into {@code target}: a new row or the one loaded for this edit. */
    void copy(Product product, ProductJpaEntity target) {
        var d = product.details();
        target.setSlug(d.slug().value());
        target.setName(d.name());
        target.setDescription(d.description());
        target.setMaterial(d.material());
        target.setCare(d.care());
        target.setCategoryId(d.categoryId().value());
        target.setGender(d.gender());
        target.setSport(d.sport());
        target.setMaxQuantityPerOrder(d.maxQuantityPerOrder());
        target.setExcludedFromPromotions(d.excludedFromPromotions());
        target.setStatus(product.status());
        target.setFirstPublishedAt(product.firstPublishedAt().orElse(null));
        target.setCreatedAt(product.createdAt());
        target.setUpdatedAt(product.updatedAt());
        syncVariants(product.variants(), target.getVariants());
    }

    private static void syncVariants(List<Variant> variants, List<VariantJpaEntity> rows) {
        var byId = index(rows, VariantJpaEntity::getId);
        for (var variant : variants) {
            var row = byId.get(variant.id().value());
            if (row == null) {
                row = new VariantJpaEntity(variant.id().value());
                rows.add(row);
            }
            copyVariant(variant, row);
        }
        Set<UUID> kept = variants.stream().map(v -> v.id().value()).collect(Collectors.toSet());
        rows.removeIf(row -> !kept.contains(row.getId()));
    }

    private static void copyVariant(Variant variant, VariantJpaEntity row) {
        var price = variant.price();
        row.setCode(variant.code().value());
        row.setColorName(variant.colorName());
        row.setColorFamily(variant.colorFamily());
        row.setListPrice(price.listPrice());
        row.setSalePrice(price.salePrice());
        row.setSaleStartsAt(price.saleStartsAt());
        row.setSaleEndsAt(price.saleEndsAt());
        row.setSortOrder(variant.sortOrder());
        row.setCreatedAt(variant.createdAt());
        row.setUpdatedAt(variant.updatedAt());
        syncSkus(variant.skus(), row.getSkus());
        syncImages(variant.images(), row.getImages());
    }

    /** The position column is the index in the domain list (IMG-07). */
    private static void syncImages(List<ProductImage> images, List<ProductImageJpaEntity> rows) {
        var byId = index(rows, ProductImageJpaEntity::getId);
        for (int position = 0; position < images.size(); position++) {
            var image = images.get(position);
            var row = byId.get(image.id().value());
            if (row == null) {
                row = new ProductImageJpaEntity(image.id().value());
                rows.add(row);
            }
            row.setPosition(position);
            row.setMediaType(image.type().mediaType());
            row.setStorageKey(image.storageKey());
            row.setAlt(image.alt());
            row.setCreatedAt(image.createdAt());
        }
        Set<UUID> kept = images.stream().map(i -> i.id().value()).collect(Collectors.toSet());
        rows.removeIf(row -> !kept.contains(row.getId()));
    }

    private static void syncSkus(List<Sku> skus, List<SkuJpaEntity> rows) {
        var byId = index(rows, SkuJpaEntity::getId);
        for (var sku : skus) {
            var row = byId.get(sku.id().value());
            if (row == null) {
                row = new SkuJpaEntity(sku.id().value());
                rows.add(row);
            }
            row.setCode(sku.code());
            row.setSizeLabel(sku.size().value());
            row.setSizeOrder(sku.sizeOrder());
            row.setGtin(sku.gtin());
            row.setCreatedAt(sku.createdAt());
            row.setUpdatedAt(sku.updatedAt());
        }
        Set<UUID> kept = skus.stream().map(s -> s.id().value()).collect(Collectors.toSet());
        rows.removeIf(row -> !kept.contains(row.getId()));
    }

    private static <T> Map<UUID, T> index(List<T> rows, Function<T, UUID> id) {
        return rows.stream().collect(Collectors.toMap(id, Function.identity()));
    }
}
