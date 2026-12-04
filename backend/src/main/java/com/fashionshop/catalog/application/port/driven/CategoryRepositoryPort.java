package com.fashionshop.catalog.application.port.driven;

import com.fashionshop.catalog.domain.model.Category;
import com.fashionshop.catalog.domain.valueobject.CategoryId;
import com.fashionshop.catalog.domain.valueobject.CategoryPath;
import java.util.Optional;

/** Port for the read-only category tree, which migrations own. */
public interface CategoryRepositoryPort {

    Optional<Category> findById(CategoryId id);

    Optional<Category> findByPath(CategoryPath path);
}
