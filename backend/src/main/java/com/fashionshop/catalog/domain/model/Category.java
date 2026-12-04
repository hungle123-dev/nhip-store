package com.fashionshop.catalog.domain.model;

import com.fashionshop.catalog.domain.exception.CatalogErrorCode;
import com.fashionshop.catalog.domain.exception.CatalogRuleViolationException;
import com.fashionshop.catalog.domain.valueobject.CategoryId;
import com.fashionshop.catalog.domain.valueobject.CategoryPath;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/**
 * A node of the two-level category tree (ADR-0008). Reference data: created by migration and only read by
 * the application, so it has no mutators.
 */
public final class Category {

    private final CategoryId id;
    private final @Nullable CategoryId parentId;
    private final CategoryPath path;
    private final String name;
    private final int sortOrder;

    private Category(CategoryId id, @Nullable CategoryId parentId, CategoryPath path, String name, int sortOrder) {
        this.id = id;
        this.parentId = parentId;
        this.path = path;
        this.name = name;
        this.sortOrder = sortOrder;
    }

    /** Rebuilds a stored category. For repository adapters only. */
    @SuppressWarnings("checkstyle:ParameterNumber")
    public static Category restore(
            CategoryId id, @Nullable CategoryId parentId, CategoryPath path, String name, int sortOrder) {
        return new Category(id, parentId, path, name, sortOrder);
    }

    public CategoryId id() {
        return id;
    }

    public CategoryPath path() {
        return path;
    }

    public String name() {
        return name;
    }

    public int sortOrder() {
        return sortOrder;
    }

    /** Products hang on a type ({@code giay/chay-bo}), never on a group ({@code giay}), so filters stay exact. */
    public void ensureCanHoldProducts() {
        if (parentId == null) {
            throw new CatalogRuleViolationException(
                    CatalogErrorCode.CATEGORY_NOT_LEAF,
                    "Hãy chọn loại cụ thể (ví dụ giay/chay-bo), không chọn nhóm " + path + ".",
                    Map.of("category", path.value()));
        }
    }
}
