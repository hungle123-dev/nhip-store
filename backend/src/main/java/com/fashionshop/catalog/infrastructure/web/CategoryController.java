package com.fashionshop.catalog.infrastructure.web;

import com.fashionshop.catalog.application.port.driving.CategoryMenuUseCase;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Duration;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The category menu, open to guests (NAV-01, NAV-02, NAV-04). Browsers may keep an answer for a minute: a type
 * that just got its first product may show up to a minute late, which the menu can live with.
 */
@RestController
@Tag(name = "Categories")
@RequestMapping("/api/v1/categories")
class CategoryController {

    static final CacheControl ONE_MINUTE =
            CacheControl.maxAge(Duration.ofMinutes(1)).cachePublic();

    private final CategoryMenuUseCase menu;

    CategoryController(CategoryMenuUseCase menu) {
        this.menu = menu;
    }

    /** Every group with its types, and for each node the menus (MEN, WOMEN, KIDS) that have something on sale. */
    @GetMapping
    ResponseEntity<CategoryTreeResponse> tree() {
        var groups = menu.getTree().stream().map(CategoryNodeResponse::from).toList();
        return ResponseEntity.ok().cacheControl(ONE_MINUTE).body(new CategoryTreeResponse(groups));
    }

    /** One group, with its types; 404 when the path does not exist. */
    @GetMapping("/{group}")
    ResponseEntity<CategoryNodeResponse> group(@PathVariable String group) {
        return node(group);
    }

    /** One type; 404 when the path does not exist. */
    @GetMapping("/{group}/{type}")
    ResponseEntity<CategoryNodeResponse> type(@PathVariable String group, @PathVariable String type) {
        return node(group + "/" + type);
    }

    private ResponseEntity<CategoryNodeResponse> node(String path) {
        return ResponseEntity.ok().cacheControl(ONE_MINUTE).body(CategoryNodeResponse.from(menu.getCategory(path)));
    }
}
