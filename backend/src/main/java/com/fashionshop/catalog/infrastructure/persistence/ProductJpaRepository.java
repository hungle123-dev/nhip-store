package com.fashionshop.catalog.infrastructure.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface ProductJpaRepository extends JpaRepository<ProductJpaEntity, UUID> {

    boolean existsBySlug(String slug);

    @Query("SELECT COUNT(v) > 0 FROM VariantJpaEntity v WHERE v.code = :code")
    boolean existsVariantCode(String code);

    @Query("SELECT COUNT(s) > 0 FROM SkuJpaEntity s WHERE s.gtin = :gtin")
    boolean existsGtin(String gtin);

    @Query("SELECT s.id FROM SkuJpaEntity s WHERE s.code = :code")
    Optional<UUID> findSkuIdByCode(String code);
}
