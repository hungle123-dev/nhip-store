package com.fashionshop.catalog.infrastructure.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** The {@code catalog.skus} row. */
@Entity
@Table(schema = "catalog", name = "skus")
class SkuJpaEntity {

    @Id
    private UUID id;

    private String code;
    private String sizeLabel;
    private int sizeOrder;

    @Nullable
    private String gtin;

    private Instant createdAt;
    private Instant updatedAt;

    /** For JPA. */
    protected SkuJpaEntity() {}

    SkuJpaEntity(UUID id) {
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

    String getSizeLabel() {
        return sizeLabel;
    }

    void setSizeLabel(String sizeLabel) {
        this.sizeLabel = sizeLabel;
    }

    int getSizeOrder() {
        return sizeOrder;
    }

    void setSizeOrder(int sizeOrder) {
        this.sizeOrder = sizeOrder;
    }

    @Nullable
    String getGtin() {
        return gtin;
    }

    void setGtin(@Nullable String gtin) {
        this.gtin = gtin;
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
}
