package com.fashionshop.catalog.infrastructure.web;

import com.fashionshop.catalog.application.dto.ProductView;
import com.fashionshop.catalog.application.dto.ProductView.ImageView;
import com.fashionshop.catalog.application.dto.ProductView.PriceView;
import com.fashionshop.catalog.application.dto.ProductView.SkuView;
import com.fashionshop.catalog.application.dto.ProductView.VariantView;
import com.fashionshop.shared.web.MoneyResponse;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * The admin view of a product. Its version is not in the body: it travels as the {@code ETag} header.
 *
 * @param firstPublishedAt when the product first went on sale (CAT-19); {@code null} for a draft
 */
record ProductResponse(
        String id,
        String slug,
        String name,
        String description,
        String material,
        String care,
        CategoryResponse category,
        ApiGender gender,
        @Nullable String sport,
        ApiProductStatus status,
        @Nullable Instant firstPublishedAt,
        int maxQuantityPerOrder,
        boolean excludedFromPromotions,
        List<VariantResponse> variants,
        Instant createdAt,
        Instant updatedAt) {

    static ProductResponse from(ProductView p) {
        return new ProductResponse(
                p.id().toString(),
                p.slug(),
                p.name(),
                p.description(),
                p.material(),
                p.care(),
                new CategoryResponse(p.category().path(), p.category().name()),
                ApiGender.valueOf(p.gender()),
                p.sport(),
                ApiProductStatus.valueOf(p.status()),
                p.firstPublishedAt(),
                p.maxQuantityPerOrder(),
                p.excludedFromPromotions(),
                p.variants().stream().map(VariantResponse::of).toList(),
                p.createdAt(),
                p.updatedAt());
    }

    record CategoryResponse(String path, String name) {}

    /** @param images in display order: the first is the main image, the second the hover image (IMG-07) */
    record VariantResponse(
            String code,
            String colorName,
            ApiColorFamily colorFamily,
            PriceResponse price,
            List<SkuResponse> skus,
            List<ImageResponse> images) {

        static VariantResponse of(VariantView v) {
            return new VariantResponse(
                    v.code(),
                    v.colorName(),
                    ApiColorFamily.valueOf(v.colorFamily()),
                    PriceResponse.of(v.price()),
                    v.skus().stream().map(SkuResponse::of).toList(),
                    v.images().stream().map(ImageResponse::of).toList());
        }
    }

    /**
     * @param url the original file, loadable as is; resizing and WebP/AVIF are the storefront's job (IMG-09)
     * @param role follows the position in the list (IMG-07); it changes only by reordering
     */
    record ImageResponse(UUID id, String url, String alt, ApiImageRole role) {

        static ImageResponse of(ImageView image) {
            return new ImageResponse(image.id(), image.url(), image.alt(), ApiImageRole.valueOf(image.role()));
        }
    }

    /** {@code currentPrice} and {@code discountPercent} follow BR-02 at the time of the response. */
    record PriceResponse(
            MoneyResponse listPrice,
            @Nullable MoneyResponse salePrice,
            @Nullable Instant saleStartsAt,
            @Nullable Instant saleEndsAt,
            MoneyResponse currentPrice,
            int discountPercent) {

        static PriceResponse of(PriceView price) {
            var sale = price.salePrice();
            return new PriceResponse(
                    MoneyResponse.vnd(price.listPrice()),
                    sale == null ? null : MoneyResponse.vnd(sale),
                    price.saleStartsAt(),
                    price.saleEndsAt(),
                    MoneyResponse.vnd(price.currentPrice()),
                    price.discountPercent());
        }
    }

    record SkuResponse(
            String code,
            String size,
            int sizeOrder,
            @Nullable String gtin) {

        static SkuResponse of(SkuView sku) {
            return new SkuResponse(sku.code(), sku.size(), sku.sizeOrder(), sku.gtin());
        }
    }
}
