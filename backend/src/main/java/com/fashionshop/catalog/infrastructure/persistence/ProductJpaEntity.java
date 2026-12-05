package com.fashionshop.catalog.infrastructure.persistence;

import com.fashionshop.catalog.domain.model.Gender;
import com.fashionshop.catalog.domain.model.ProductStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * The {@code catalog.products} row. Shaped like the table, holds no rules: those live in the domain
 * {@code Product}, and {@code ProductMapper} copies between the two (lesson G3.07 8.4).
 */
@Entity
@Table(schema = "catalog", name = "products")
class ProductJpaEntity {

    @Id
    private UUID id;

    private String slug;
    private String name;
    private String description;
    private String material;
    private String care;
    private UUID categoryId;

    @Enumerated(EnumType.STRING)
    private Gender gender;

    @Nullable
    private String sport;

    @Enumerated(EnumType.STRING)
    private ProductStatus status;

    @Nullable
    private Instant firstPublishedAt;

    @Column(name = "max_qty_per_order")
    private int maxQuantityPerOrder;

    @Column(name = "is_excluded_from_promotions")
    private boolean excludedFromPromotions;

    private Instant createdAt;
    private Instant updatedAt;

    /** Optimistic lock checked by Hibernate on every UPDATE; {@code null} until inserted. */
    @Version
    @Nullable
    private Long version;

    /** Colourways load lazily; {@code default_batch_fetch_size} fetches them for many products in one query. */
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "product_id", nullable = false, updatable = false)
    @OrderBy("sortOrder")
    private List<VariantJpaEntity> variants = new ArrayList<>();

    /** For JPA. */
    protected ProductJpaEntity() {}

    ProductJpaEntity(UUID id) {
        this.id = id;
    }

    long currentVersion() {
        return version == null ? 0 : version;
    }

    UUID getId() {
        return id;
    }

    String getSlug() {
        return slug;
    }

    void setSlug(String slug) {
        this.slug = slug;
    }

    String getName() {
        return name;
    }

    void setName(String name) {
        this.name = name;
    }

    String getDescription() {
        return description;
    }

    void setDescription(String description) {
        this.description = description;
    }

    String getMaterial() {
        return material;
    }

    void setMaterial(String material) {
        this.material = material;
    }

    String getCare() {
        return care;
    }

    void setCare(String care) {
        this.care = care;
    }

    UUID getCategoryId() {
        return categoryId;
    }

    void setCategoryId(UUID categoryId) {
        this.categoryId = categoryId;
    }

    Gender getGender() {
        return gender;
    }

    void setGender(Gender gender) {
        this.gender = gender;
    }

    @Nullable
    String getSport() {
        return sport;
    }

    void setSport(@Nullable String sport) {
        this.sport = sport;
    }

    ProductStatus getStatus() {
        return status;
    }

    void setStatus(ProductStatus status) {
        this.status = status;
    }

    @Nullable
    Instant getFirstPublishedAt() {
        return firstPublishedAt;
    }

    void setFirstPublishedAt(@Nullable Instant firstPublishedAt) {
        this.firstPublishedAt = firstPublishedAt;
    }

    int getMaxQuantityPerOrder() {
        return maxQuantityPerOrder;
    }

    void setMaxQuantityPerOrder(int maxQuantityPerOrder) {
        this.maxQuantityPerOrder = maxQuantityPerOrder;
    }

    boolean isExcludedFromPromotions() {
        return excludedFromPromotions;
    }

    void setExcludedFromPromotions(boolean excludedFromPromotions) {
        this.excludedFromPromotions = excludedFromPromotions;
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

    @Nullable
    Long getVersion() {
        return version;
    }

    List<VariantJpaEntity> getVariants() {
        return variants;
    }
}
