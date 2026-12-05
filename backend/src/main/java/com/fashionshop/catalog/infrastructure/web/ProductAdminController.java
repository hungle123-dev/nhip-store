package com.fashionshop.catalog.infrastructure.web;

import com.fashionshop.catalog.application.dto.AddSkuCommand;
import com.fashionshop.catalog.application.dto.AddVariantCommand;
import com.fashionshop.catalog.application.dto.ChangeVariantPriceCommand;
import com.fashionshop.catalog.application.dto.CreateProductCommand;
import com.fashionshop.catalog.application.dto.ProductView;
import com.fashionshop.catalog.application.dto.RemoveSkuCommand;
import com.fashionshop.catalog.application.dto.UpdateProductDetailsCommand;
import com.fashionshop.catalog.application.dto.UpdateVariantCommand;
import com.fashionshop.catalog.application.port.driving.AddSkuUseCase;
import com.fashionshop.catalog.application.port.driving.AddVariantUseCase;
import com.fashionshop.catalog.application.port.driving.ChangeVariantPriceUseCase;
import com.fashionshop.catalog.application.port.driving.CreateProductUseCase;
import com.fashionshop.catalog.application.port.driving.ProductQueryUseCase;
import com.fashionshop.catalog.application.port.driving.RemoveSkuUseCase;
import com.fashionshop.catalog.application.port.driving.UpdateProductDetailsUseCase;
import com.fashionshop.catalog.application.port.driving.UpdateVariantUseCase;
import com.fashionshop.shared.web.ETags;
import com.fashionshop.shared.web.PageResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Back-office product editing (US-22). Products are addressed by ID here, not slug, because a draft's slug
 * may still change. Every edit must send {@code If-Match} with the ETag it last saw: missing is 428, stale is
 * 412, so two admins never silently overwrite each other (lesson G4.01 10, G4.07 5).
 */
@RestController
@Tag(name = "Admin products")
@RequestMapping("/api/v1/admin/products")
class ProductAdminController {

    private final CreateProductUseCase createProduct;
    private final ProductQueryUseCase productQuery;
    private final UpdateProductDetailsUseCase updateDetails;
    private final AddVariantUseCase addVariant;
    private final UpdateVariantUseCase updateVariant;
    private final ChangeVariantPriceUseCase changePrice;
    private final AddSkuUseCase addSku;
    private final RemoveSkuUseCase removeSku;

    ProductAdminController(
            CreateProductUseCase createProduct,
            ProductQueryUseCase productQuery,
            UpdateProductDetailsUseCase updateDetails,
            AddVariantUseCase addVariant,
            UpdateVariantUseCase updateVariant,
            ChangeVariantPriceUseCase changePrice,
            AddSkuUseCase addSku,
            RemoveSkuUseCase removeSku) {
        this.createProduct = createProduct;
        this.productQuery = productQuery;
        this.updateDetails = updateDetails;
        this.addVariant = addVariant;
        this.updateVariant = updateVariant;
        this.changePrice = changePrice;
        this.addSku = addSku;
        this.removeSku = removeSku;
    }

    @PostMapping
    ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductDetailsRequest request) {
        var view = createProduct.execute(new CreateProductCommand(request.toInput()));
        var location = URI.create("/api/v1/admin/products/" + view.id());
        return respond(ResponseEntity.created(location), view);
    }

    /** CAT-24, CAT-28, CAT-29: {@code ?status=DRAFT&status=ACTIVE&q=giay&page=1&size=24}. */
    @GetMapping
    PageResponse<ProductSummaryResponse> list(@Valid ProductListParams params) {
        return PageResponse.from(productQuery.listProducts(params.toQuery())).map(ProductSummaryResponse::from);
    }

    @GetMapping("/{id}")
    ResponseEntity<ProductResponse> get(@PathVariable UUID id) {
        return respond(ResponseEntity.ok(), productQuery.getProduct(id));
    }

    @PutMapping("/{id}")
    ResponseEntity<ProductResponse> update(
            @PathVariable UUID id,
            @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) @Nullable String ifMatch,
            @Valid @RequestBody ProductDetailsRequest request) {
        var command = new UpdateProductDetailsCommand(id, ETags.requireVersion(ifMatch), request.toInput());
        return respond(ResponseEntity.ok(), updateDetails.execute(command));
    }

    @PostMapping("/{id}/variants")
    ResponseEntity<ProductResponse> addVariant(
            @PathVariable UUID id,
            @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) @Nullable String ifMatch,
            @Valid @RequestBody AddVariantRequest request) {
        var command = new AddVariantCommand(
                id,
                ETags.requireVersion(ifMatch),
                request.code(),
                request.colorName(),
                request.colorFamily().name(),
                request.price().toInput());
        return respond(ResponseEntity.status(HttpStatus.CREATED), addVariant.execute(command));
    }

    @PutMapping("/{id}/variants/{code}")
    ResponseEntity<ProductResponse> updateVariant(
            @PathVariable UUID id,
            @PathVariable String code,
            @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) @Nullable String ifMatch,
            @Valid @RequestBody UpdateVariantRequest request) {
        var command = new UpdateVariantCommand(
                id,
                ETags.requireVersion(ifMatch),
                code,
                request.colorName(),
                request.colorFamily().name());
        return respond(ResponseEntity.ok(), updateVariant.execute(command));
    }

    @PutMapping("/{id}/variants/{code}/price")
    ResponseEntity<ProductResponse> changePrice(
            @PathVariable UUID id,
            @PathVariable String code,
            @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) @Nullable String ifMatch,
            @Valid @RequestBody PriceRequest request) {
        var command = new ChangeVariantPriceCommand(id, ETags.requireVersion(ifMatch), code, request.toInput());
        return respond(ResponseEntity.ok(), changePrice.execute(command));
    }

    @PostMapping("/{id}/variants/{code}/skus")
    ResponseEntity<ProductResponse> addSku(
            @PathVariable UUID id,
            @PathVariable String code,
            @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) @Nullable String ifMatch,
            @Valid @RequestBody AddSkuRequest request) {
        var command = new AddSkuCommand(
                id, ETags.requireVersion(ifMatch), code, request.size(), request.sizeOrder(), request.gtin());
        return respond(ResponseEntity.status(HttpStatus.CREATED), addSku.execute(command));
    }

    @DeleteMapping("/{id}/variants/{code}/skus/{skuCode}")
    ResponseEntity<Void> removeSku(
            @PathVariable UUID id,
            @PathVariable String code,
            @PathVariable String skuCode,
            @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) @Nullable String ifMatch) {
        var command = new RemoveSkuCommand(id, ETags.requireVersion(ifMatch), code, skuCode);
        var view = removeSku.execute(command);
        return ResponseEntity.noContent().eTag(ETags.of(view.version())).build();
    }

    private ResponseEntity<ProductResponse> respond(ResponseEntity.BodyBuilder builder, ProductView view) {
        return builder.eTag(ETags.of(view.version())).body(ProductResponse.from(view));
    }
}
