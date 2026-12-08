package com.fashionshop.catalog.application.port.driven;

import com.fashionshop.catalog.domain.model.Gender;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Port: the category tree for the shop's menu (NAV-01, NAV-02). The whole tree is about twenty rows, so it is
 * always read at once and put together in memory.
 */
public interface CategoryMenuPort {

    /** Every category, in display order within its parent. */
    List<CategoryRow> categories();

    /**
     * @param parentId null for a group ({@code giay}), the group's ID for a type ({@code giay/chay-bo})
     * @param onSaleFor the genders that have at least one product on sale directly in this category; a group
     *     holds no products itself, so its set is empty
     */
    record CategoryRow(
            UUID id, @Nullable UUID parentId, String path, String name, int sortOrder, Set<Gender> onSaleFor) {

        public CategoryRow {
            onSaleFor = Set.copyOf(onSaleFor);
        }
    }
}
