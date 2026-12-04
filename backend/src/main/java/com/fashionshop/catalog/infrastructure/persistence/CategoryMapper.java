package com.fashionshop.catalog.infrastructure.persistence;

import com.fashionshop.catalog.domain.model.Category;
import com.fashionshop.catalog.domain.valueobject.CategoryId;
import com.fashionshop.catalog.domain.valueobject.CategoryPath;
import org.springframework.stereotype.Component;

/** Reads a category row into the domain. One way only: migrations own the table. */
@Component
class CategoryMapper {

    Category toDomain(CategoryJpaEntity e) {
        return Category.restore(
                new CategoryId(e.getId()),
                e.getParentId() == null ? null : new CategoryId(e.getParentId()),
                new CategoryPath(e.getPath()),
                e.getName(),
                e.getSortOrder());
    }
}
