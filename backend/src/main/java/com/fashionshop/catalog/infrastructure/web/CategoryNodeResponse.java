package com.fashionshop.catalog.infrastructure.web;

import com.fashionshop.catalog.application.dto.CategoryNodeView;
import java.util.List;

/**
 * A node of the category menu (NAV-01). {@code genders} lists the menus that show it (NAV-02): never
 * {@code UNISEX}, whose products are counted under men and women.
 */
record CategoryNodeResponse(
        String path, String name, int sortOrder, List<ApiGender> genders, List<CategoryNodeResponse> children) {

    static CategoryNodeResponse from(CategoryNodeView view) {
        return new CategoryNodeResponse(
                view.path(),
                view.name(),
                view.sortOrder(),
                view.genders().stream().map(ApiGender::valueOf).toList(),
                view.children().stream().map(CategoryNodeResponse::from).toList());
    }
}
