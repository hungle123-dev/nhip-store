package com.fashionshop.catalog.application.dto;

import com.fashionshop.catalog.domain.model.Category;
import com.fashionshop.catalog.domain.model.ImageRole;
import com.fashionshop.catalog.domain.model.Product;
import com.fashionshop.catalog.domain.model.ProductImage;
import com.fashionshop.catalog.domain.model.Sku;
import com.fashionshop.catalog.domain.model.Variant;
import com.fashionshop.catalog.domain.valueobject.VariantPrice;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.UnaryOperator;
import java.util.stream.IntStream;
import org.jspecify.annotations.Nullable;

/**
 * A read-only snapshot of a product in plain values, taken inside the use case's transaction (lesson G3.09
 * 13.3). The web layer builds JSON from it without ever seeing a domain type, and nothing lazy is left to
 * load after the transaction has closed ({@code open-in-view} is off).
 */
public record ProductView(
        UUID id,
        String slug,
        String name,
        String description,
        String material,
        String care,
        CategoryView category,
        String gender,
        @Nullable String sport,
        String status,
        @Nullable Instant firstPublishedAt,
        int maxQuantityPerOrder,
        boolean excludedFromPromotions,
        List<VariantView> variants,
        long version,
        Instant createdAt,
        Instant updatedAt) {

    public ProductView {
        variants = List.copyOf(variants);
    }

    /** @param imageUrl turns a stored image key into the address clients load (IMG-09) */
    public static ProductView from(Product p, Category category, Instant now, UnaryOperator<String> imageUrl) {
        var d = p.details();
        return new ProductView(
                p.id().value(),
                d.slug().value(),
                d.name(),
                d.description(),
                d.material(),
                d.care(),
                new CategoryView(category.path().value(), category.name()),
                d.gender().name(),
                d.sport(),
                p.status().name(),
                p.firstPublishedAt().orElse(null),
                d.maxQuantityPerOrder(),
                d.excludedFromPromotions(),
                p.variants().stream().map(v -> VariantView.of(v, now, imageUrl)).toList(),
                p.version(),
                p.createdAt(),
                p.updatedAt());
    }

    public record CategoryView(String path, String name) {}

    /** @param images in display order: the first is the main image, the second the hover image (IMG-07) */
    public record VariantView(
            String code,
            String colorName,
            String colorFamily,
            PriceView price,
            List<SkuView> skus,
            List<ImageView> images) {

        public VariantView {
            skus = List.copyOf(skus);
            images = List.copyOf(images);
        }

        static VariantView of(Variant v, Instant now, UnaryOperator<String> imageUrl) {
            return new VariantView(
                    v.code().value(),
                    v.colorName(),
                    v.colorFamily().name(),
                    PriceView.of(v.price(), now),
                    v.skus().stream().map(SkuView::of).toList(),
                    images(v.images(), imageUrl));
        }

        private static List<ImageView> images(List<ProductImage> images, UnaryOperator<String> imageUrl) {
            return IntStream.range(0, images.size())
                    .mapToObj(position -> ImageView.of(images.get(position), position, imageUrl))
                    .toList();
        }
    }

    /** @param role {@link ImageRole} name, worked out from the image's position (IMG-07) */
    public record ImageView(UUID id, String url, String alt, String role) {

        static ImageView of(ProductImage image, int position, UnaryOperator<String> imageUrl) {
            return new ImageView(
                    image.id().value(),
                    imageUrl.apply(image.storageKey()),
                    image.alt(),
                    ImageRole.at(position).name());
        }
    }

    /** Amounts in whole đồng. {@code currentPrice} and {@code discountPercent} follow BR-02 at {@code now}. */
    public record PriceView(
            long listPrice,
            @Nullable Long salePrice,
            @Nullable Instant saleStartsAt,
            @Nullable Instant saleEndsAt,
            long currentPrice,
            int discountPercent) {

        static PriceView of(VariantPrice price, Instant now) {
            var sale = price.salePrice();
            return new PriceView(
                    price.listPrice().amount(),
                    sale == null ? null : sale.amount(),
                    price.saleStartsAt(),
                    price.saleEndsAt(),
                    price.currentPrice(now).amount(),
                    price.discountPercent(now));
        }
    }

    public record SkuView(
            String code,
            String size,
            int sizeOrder,
            @Nullable String gtin) {

        static SkuView of(Sku sku) {
            return new SkuView(sku.code(), sku.size().value(), sku.sizeOrder(), sku.gtin());
        }
    }
}
