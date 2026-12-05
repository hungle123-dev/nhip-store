package com.fashionshop.catalog.infrastructure.persistence;

import com.fashionshop.catalog.domain.model.ColorFamily;
import com.fashionshop.shared.domain.Money;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** The {@code catalog.product_variants} row; {@link Money} columns go through the shared MoneyConverter. */
@Entity
@Table(schema = "catalog", name = "product_variants")
class VariantJpaEntity {

    @Id
    private UUID id;

    private String code;
    private String colorName;

    @Enumerated(EnumType.STRING)
    private ColorFamily colorFamily;

    private Money listPrice;

    @Nullable
    private Money salePrice;

    @Nullable
    private Instant saleStartsAt;

    @Nullable
    private Instant saleEndsAt;

    private int sortOrder;
    private Instant createdAt;
    private Instant updatedAt;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "variant_id", nullable = false, updatable = false)
    @OrderBy("sizeOrder, sizeLabel")
    private List<SkuJpaEntity> skus = new ArrayList<>();

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "variant_id", nullable = false, updatable = false)
    @OrderBy("position")
    private List<ProductImageJpaEntity> images = new ArrayList<>();

    /** For JPA. */
    protected VariantJpaEntity() {}

    VariantJpaEntity(UUID id) {
        this.id = id;
    }

    UUID getId() {
        return id;
    }

    String getCode() {
        return code;
    }

    void setCode(String code) {
        this.code = code;
    }

    String getColorName() {
        return colorName;
    }

    void setColorName(String colorName) {
        this.colorName = colorName;
    }

    ColorFamily getColorFamily() {
        return colorFamily;
    }

    void setColorFamily(ColorFamily colorFamily) {
        this.colorFamily = colorFamily;
    }

    Money getListPrice() {
        return listPrice;
    }

    void setListPrice(Money listPrice) {
        this.listPrice = listPrice;
    }

    @Nullable
    Money getSalePrice() {
        return salePrice;
    }

    void setSalePrice(@Nullable Money salePrice) {
        this.salePrice = salePrice;
    }

    @Nullable
    Instant getSaleStartsAt() {
        return saleStartsAt;
    }

    void setSaleStartsAt(@Nullable Instant saleStartsAt) {
        this.saleStartsAt = saleStartsAt;
    }

    @Nullable
    Instant getSaleEndsAt() {
        return saleEndsAt;
    }

    void setSaleEndsAt(@Nullable Instant saleEndsAt) {
        this.saleEndsAt = saleEndsAt;
    }

    int getSortOrder() {
        return sortOrder;
    }

    void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }

    Instant getCreatedAt() {
        return createdAt;
    }

    void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    Instant getUpdatedAt() {
        return updatedAt;
    }

    void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    List<SkuJpaEntity> getSkus() {
        return skus;
    }

    List<ProductImageJpaEntity> getImages() {
        return images;
    }
}
