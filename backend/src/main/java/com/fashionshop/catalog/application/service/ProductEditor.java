package com.fashionshop.catalog.application.service;

import com.fashionshop.catalog.application.dto.PriceInput;
import com.fashionshop.catalog.application.dto.ProductDetailsInput;
import com.fashionshop.catalog.application.dto.ProductView;
import com.fashionshop.catalog.application.port.driven.CategoryRepositoryPort;
import com.fashionshop.catalog.application.port.driven.ImageStoragePort;
import com.fashionshop.catalog.application.port.driven.ProductRepositoryPort;
import com.fashionshop.catalog.domain.exception.CatalogErrorCode;
import com.fashionshop.catalog.domain.exception.CatalogItemNotFoundException;
import com.fashionshop.catalog.domain.exception.CatalogRuleViolationException;
import com.fashionshop.catalog.domain.model.Category;
import com.fashionshop.catalog.domain.model.Gender;
import com.fashionshop.catalog.domain.model.Product;
import com.fashionshop.catalog.domain.valueobject.CatalogPolicy;
import com.fashionshop.catalog.domain.valueobject.CategoryPath;
import com.fashionshop.catalog.domain.valueobject.ProductDetails;
import com.fashionshop.catalog.domain.valueobject.ProductId;
import com.fashionshop.catalog.domain.valueobject.Slug;
import com.fashionshop.catalog.domain.valueobject.VariantCode;
import com.fashionshop.catalog.domain.valueobject.VariantPrice;
import com.fashionshop.shared.domain.Money;
import java.time.Clock;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import org.springframework.stereotype.Component;

/**
 * The steps every admin edit shares: load, check the version the admin saw, change through the root, save,
 * return a snapshot. Also turns plain input values into domain types. Runs inside the caller's transaction;
 * it opens none itself.
 */
@Component
class ProductEditor {

    private final ProductRepositoryPort products;
    private final CategoryRepositoryPort categories;
    private final ImageStoragePort images;
    private final CatalogPolicy policy;
    private final Clock clock;

    ProductEditor(
            ProductRepositoryPort products,
            CategoryRepositoryPort categories,
            ImageStoragePort images,
            CatalogPolicy policy,
            Clock clock) {
        this.products = products;
        this.categories = categories;
        this.images = images;
        this.policy = policy;
        this.clock = clock;
    }

    ProductView edit(UUID productId, long expectedVersion, Consumer<Product> change) {
        var product = load(productId);
        product.ensureVersion(expectedVersion);
        change.accept(product);
        return view(products.save(product));
    }

    Product load(UUID productId) {
        var id = new ProductId(productId);
        return products.findById(id).orElseThrow(() -> CatalogItemNotFoundException.product(id));
    }

    ProductView view(Product product) {
        var category = categories
                .findById(product.categoryId())
                .orElseThrow(() -> new IllegalStateException("Product " + product.id() + " has no category"));
        return ProductView.from(product, category, clock.instant(), images::publicUrl);
    }

    /** Turns what the admin typed into domain details: the category must exist and be a type, not a group. */
    ProductDetails details(ProductDetailsInput input) {
        var path = new CategoryPath(input.category());
        Category category = categories
                .findByPath(path)
                .orElseThrow(() -> new CatalogRuleViolationException(
                        CatalogErrorCode.CATEGORY_NOT_FOUND,
                        "Không có danh mục " + path + ".",
                        Map.of("category", path.value())));
        category.ensureCanHoldProducts();
        var limit = input.maxQuantityPerOrder() == null ? policy.maxQuantityPerOrder() : input.maxQuantityPerOrder();
        return new ProductDetails(
                new Slug(input.slug()),
                input.name(),
                input.description(),
                input.material(),
                input.care(),
                category.id(),
                Gender.valueOf(input.gender()),
                input.sport(),
                limit,
                input.excludedFromPromotions());
    }

    /** A colourway named in the URL. A code that cannot exist is simply not found, like an unknown one. */
    static VariantCode existingVariant(String code) {
        if (code.length() > VariantCode.MAX_LENGTH || !code.matches(VariantCode.PATTERN)) {
            throw CatalogItemNotFoundException.variant(code);
        }
        return new VariantCode(code);
    }

    /** Whole đồng into a domain price; VariantPrice enforces BR-02 as it is built. */
    static VariantPrice price(PriceInput input) {
        var sale = input.salePrice();
        return new VariantPrice(
                Money.of(input.listPrice()),
                sale == null ? null : Money.of(sale),
                input.saleStartsAt(),
                input.saleEndsAt());
    }

    CatalogPolicy policy() {
        return policy;
    }
}
