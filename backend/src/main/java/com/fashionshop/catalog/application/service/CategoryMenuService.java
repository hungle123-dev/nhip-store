package com.fashionshop.catalog.application.service;

import com.fashionshop.catalog.application.dto.CategoryNodeView;
import com.fashionshop.catalog.application.port.driven.CategoryMenuPort;
import com.fashionshop.catalog.application.port.driven.CategoryMenuPort.CategoryRow;
import com.fashionshop.catalog.application.port.driving.CategoryMenuUseCase;
import com.fashionshop.catalog.domain.exception.CatalogItemNotFoundException;
import com.fashionshop.catalog.domain.model.Gender;
import com.fashionshop.shared.security.Permissions;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * NAV-01, NAV-02, NAV-04. The tree is put together from one flat read: two levels are fixed by the schema
 * ({@code ck_categories_depth}), so a recursive query would add nothing.
 */
@Service
@Transactional(readOnly = true)
@PreAuthorize(Permissions.PUBLIC)
class CategoryMenuService implements CategoryMenuUseCase {

    private final CategoryMenuPort menu;

    CategoryMenuService(CategoryMenuPort menu) {
        this.menu = menu;
    }

    @Override
    public List<CategoryNodeView> getTree() {
        var rows = menu.categories();
        Map<UUID, List<CategoryRow>> typesByGroup = rows.stream()
                .filter(row -> row.parentId() != null)
                .collect(Collectors.groupingBy(CategoryRow::parentId));
        return rows.stream()
                .filter(row -> row.parentId() == null)
                .map(group -> group(group, typesByGroup.getOrDefault(group.id(), List.of())))
                .toList();
    }

    /** The tree is a few rows, so a single node is found in it rather than read by its own query. */
    @Override
    public CategoryNodeView getCategory(String path) {
        return getTree().stream()
                .flatMap(group -> Stream.concat(Stream.of(group), group.children().stream()))
                .filter(node -> node.path().equals(path))
                .findFirst()
                .orElseThrow(() -> CatalogItemNotFoundException.category(path));
    }

    private static CategoryNodeView group(CategoryRow group, List<CategoryRow> types) {
        var children = types.stream()
                .map(type -> node(type, menus(type.onSaleFor()), List.of()))
                .toList();
        var genders = EnumSet.noneOf(Gender.class);
        types.forEach(type -> genders.addAll(menus(type.onSaleFor())));
        return node(group, genders, children);
    }

    private static CategoryNodeView node(CategoryRow row, Collection<Gender> genders, List<CategoryNodeView> children) {
        var names = Gender.MENUS.stream()
                .filter(genders::contains)
                .map(Gender::name)
                .toList();
        return new CategoryNodeView(row.path(), row.name(), row.sortOrder(), names, children);
    }

    private static EnumSet<Gender> menus(Collection<Gender> onSaleFor) {
        var menus = EnumSet.noneOf(Gender.class);
        onSaleFor.forEach(gender -> menus.addAll(gender.menus()));
        return menus;
    }
}
