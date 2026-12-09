package com.fashionshop.catalog.infrastructure.persistence;

import com.fashionshop.catalog.application.port.driven.ProductRepositoryPort;
import com.fashionshop.catalog.domain.exception.CatalogErrorCode;
import com.fashionshop.catalog.domain.exception.CatalogException;
import com.fashionshop.catalog.domain.model.Product;
import com.fashionshop.catalog.domain.valueobject.ProductId;
import com.fashionshop.catalog.domain.valueobject.Slug;
import com.fashionshop.catalog.domain.valueobject.VariantCode;
import com.fashionshop.shared.domain.SkuId;
import java.util.Map;
import java.util.Optional;
import org.hibernate.exception.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Component;

@Component
class ProductPersistenceAdapter implements ProductRepositoryPort {

    private static final Logger log = LoggerFactory.getLogger(ProductPersistenceAdapter.class);

    /** Unique constraints that mean "already used" rather than a bug, and what to tell the admin. */
    static final Map<String, Taken> TAKEN = Map.of(
            "ux_products_slug", new Taken(CatalogErrorCode.SLUG_TAKEN, "Đường dẫn đã được dùng."),
            "ux_product_variants_code", new Taken(CatalogErrorCode.VARIANT_CODE_TAKEN, "Mã phối màu đã được dùng."),
            "ux_product_variants_product_color",
                    new Taken(CatalogErrorCode.DUPLICATE_COLOR, "Sản phẩm đã có phối màu này."),
            "ux_skus_variant_size", new Taken(CatalogErrorCode.DUPLICATE_SIZE, "Phối màu đã có size này."),
            // The SKU code is the colourway code plus the size, and sizes have no '-', so two equal codes are the
            // same size of the same colourway. PostgreSQL checks this constraint first, so a race on one size
            // ends here, not at ux_skus_variant_size.
            "ux_skus_code", new Taken(CatalogErrorCode.DUPLICATE_SIZE, "Phối màu đã có size này."),
            "ux_skus_gtin", new Taken(CatalogErrorCode.GTIN_TAKEN, "Mã vạch đã được dùng."));

    private final ProductJpaRepository jpa;
    private final ProductMapper mapper;

    ProductPersistenceAdapter(ProductJpaRepository jpa, ProductMapper mapper) {
        this.jpa = jpa;
        this.mapper = mapper;
    }

    @Override
    public Optional<Product> findById(ProductId id) {
        return jpa.findById(id.value()).map(mapper::toDomain);
    }

    @Override
    public Product save(Product product) {
        var row = jpa.findById(product.id().value())
                .orElseGet(() -> new ProductJpaEntity(product.id().value()));
        if (row.currentVersion() != product.version()) {
            // The product was read at another version than the row now holds: someone saved in between.
            throw new ObjectOptimisticLockingFailureException(
                    ProductJpaEntity.class, product.id().value());
        }
        mapper.copy(product, row);
        try {
            return mapper.toDomain(jpa.saveAndFlush(row));
        } catch (DataIntegrityViolationException e) {
            throw translate(e);
        }
    }

    @Override
    public boolean existsBySlug(Slug slug) {
        return jpa.existsBySlug(slug.value());
    }

    @Override
    public boolean existsByVariantCode(VariantCode code) {
        return jpa.existsVariantCode(code.value());
    }

    @Override
    public boolean existsByGtin(String gtin) {
        return jpa.existsGtin(gtin);
    }

    @Override
    public Optional<SkuId> findSkuIdByCode(String code) {
        return jpa.findSkuIdByCode(code).map(SkuId::new);
    }

    /**
     * Two admins passed the "exists?" check at the same moment; the database constraint is the real guard. Handled, so
     * WARN; any other violation is a bug and goes up unchanged.
     */
    private static RuntimeException translate(DataIntegrityViolationException e) {
        if (e.getCause() instanceof ConstraintViolationException violation && violation.getConstraintName() != null) {
            var taken = TAKEN.get(violation.getConstraintName());
            if (taken != null) {
                log.warn("Unique constraint caught a concurrent write constraint={}", violation.getConstraintName());
                return CatalogException.taken(taken.error(), taken.message());
            }
        }
        return e;
    }

    private record Taken(CatalogErrorCode error, String message) {}
}
