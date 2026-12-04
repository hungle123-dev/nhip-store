package com.fashionshop.catalog.infrastructure.persistence;

import com.fashionshop.catalog.application.port.driven.CategoryRepositoryPort;
import com.fashionshop.catalog.domain.model.Category;
import com.fashionshop.catalog.domain.valueobject.CategoryId;
import com.fashionshop.catalog.domain.valueobject.CategoryPath;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
class CategoryPersistenceAdapter implements CategoryRepositoryPort {

    private final CategoryJpaRepository jpa;
    private final CategoryMapper mapper;

    CategoryPersistenceAdapter(CategoryJpaRepository jpa, CategoryMapper mapper) {
        this.jpa = jpa;
        this.mapper = mapper;
    }

    @Override
    public Optional<Category> findById(CategoryId id) {
        return jpa.findById(id.value()).map(mapper::toDomain);
    }

    @Override
    public Optional<Category> findByPath(CategoryPath path) {
        return jpa.findByPath(path.value()).map(mapper::toDomain);
    }
}
