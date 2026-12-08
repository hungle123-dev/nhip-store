package com.fashionshop.catalog.application.dto;

import java.util.List;

/**
 * A node of the shop's category menu (NAV-01).
 *
 * @param genders names of the menus (MEN, WOMEN, KIDS) with at least one product on sale here or, for a group,
 *     in one of its types (NAV-02); the menu hides the node under the others
 * @param children the types of a group in display order; empty for a type
 */
public record CategoryNodeView(
        String path, String name, int sortOrder, List<String> genders, List<CategoryNodeView> children) {

    public CategoryNodeView {
        genders = List.copyOf(genders);
        children = List.copyOf(children);
    }
}
