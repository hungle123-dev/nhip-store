package com.fashionshop.catalog.infrastructure.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import org.hibernate.annotations.Immutable;
import org.jspecify.annotations.Nullable;

/** The {@code catalog.categories} row. Migrations own this table; the application only reads it. */
@Entity
@Immutable
@Table(schema = "catalog", name = "categories")
class CategoryJpaEntity {

    @Id
    private UUID id;

    @Nullable
    private UUID parentId;

    private String slug;
    private String path;
    private String name;
    private int sortOrder;

    /** For JPA. */
    protected CategoryJpaEntity() {}

    UUID getId() {
        return id;
    }

    @Nullable
    UUID getParentId() {
        return parentId;
    }

    String getSlug() {
        return slug;
    }

    String getPath() {
        return path;
    }

    String getName() {
        return name;
    }

    int getSortOrder() {
        return sortOrder;
    }
}
