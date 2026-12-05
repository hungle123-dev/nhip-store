package com.fashionshop.catalog.infrastructure.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** The {@code catalog.product_images} row. */
@Entity
@Table(schema = "catalog", name = "product_images")
class ProductImageJpaEntity {

    @Id
    private UUID id;

    private int position;
    private String mediaType;
    private String storageKey;
    private String alt;
    private Instant createdAt;

    /** For JPA. */
    protected ProductImageJpaEntity() {}

    ProductImageJpaEntity(UUID id) {
        this.id = id;
    }

    UUID getId() {
        return id;
    }

    int getPosition() {
        return position;
    }

    void setPosition(int position) {
        this.position = position;
    }

    String getMediaType() {
        return mediaType;
    }

    void setMediaType(String mediaType) {
        this.mediaType = mediaType;
    }

    String getStorageKey() {
        return storageKey;
    }

    void setStorageKey(String storageKey) {
        this.storageKey = storageKey;
    }

    String getAlt() {
        return alt;
    }

    void setAlt(String alt) {
        this.alt = alt;
    }

    Instant getCreatedAt() {
        return createdAt;
    }

    void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
