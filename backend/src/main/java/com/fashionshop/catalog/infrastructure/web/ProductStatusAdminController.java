package com.fashionshop.catalog.infrastructure.web;

import com.fashionshop.catalog.application.dto.ArchiveProductCommand;
import com.fashionshop.catalog.application.dto.PublishProductCommand;
import com.fashionshop.catalog.application.port.driving.ArchiveProductUseCase;
import com.fashionshop.catalog.application.port.driving.PublishProductUseCase;
import com.fashionshop.shared.web.ETags;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Putting a product on sale and taking it off (US-22). These are actions, not a field to set: publishing
 * checks what is missing (CAT-20), records the first publishing time, and fails when repeated (CAT-22). So
 * each is a {@code POST} to a named action rather than a {@code PATCH} of {@code status}, a knowing exception
 * to nouns-only URLs (lesson G4.01 3). Like every edit, it needs {@code If-Match}.
 */
@RestController
@Tag(name = "Admin products")
@RequestMapping("/api/v1/admin/products/{id}")
class ProductStatusAdminController {

    private final PublishProductUseCase publishProduct;
    private final ArchiveProductUseCase archiveProduct;

    ProductStatusAdminController(PublishProductUseCase publishProduct, ArchiveProductUseCase archiveProduct) {
        this.publishProduct = publishProduct;
        this.archiveProduct = archiveProduct;
    }

    /** CAT-19: 200 with the product on sale and its new ETag; 422 lists what is missing (CAT-20). */
    @PostMapping("/publish")
    ResponseEntity<ProductResponse> publish(
            @PathVariable UUID id,
            @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) @Nullable String ifMatch) {
        var view = publishProduct.execute(new PublishProductCommand(id, ETags.requireVersion(ifMatch)));
        return ResponseEntity.ok().eTag(ETags.of(view.version())).body(ProductResponse.from(view));
    }

    /** CAT-21: 200 with the product off sale and its new ETag; a draft or archived product is 422 (CAT-22). */
    @PostMapping("/archive")
    ResponseEntity<ProductResponse> archive(
            @PathVariable UUID id,
            @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) @Nullable String ifMatch) {
        var view = archiveProduct.execute(new ArchiveProductCommand(id, ETags.requireVersion(ifMatch)));
        return ResponseEntity.ok().eTag(ETags.of(view.version())).body(ProductResponse.from(view));
    }
}
