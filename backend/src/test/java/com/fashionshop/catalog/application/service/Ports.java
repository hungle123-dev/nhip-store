package com.fashionshop.catalog.application.service;

import static com.fashionshop.catalog.domain.CatalogFixtures.NOW;
import static com.fashionshop.catalog.domain.CatalogFixtures.POLICY;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import com.fashionshop.catalog.application.dto.PriceInput;
import com.fashionshop.catalog.application.dto.ProductDetailsInput;
import com.fashionshop.catalog.application.port.driven.CategoryRepositoryPort;
import com.fashionshop.catalog.application.port.driven.ImageStoragePort;
import com.fashionshop.catalog.application.port.driven.ProductListPort;
import com.fashionshop.catalog.application.port.driven.ProductRepositoryPort;
import com.fashionshop.catalog.domain.CatalogFixtures;
import com.fashionshop.catalog.domain.model.Category;
import com.fashionshop.catalog.domain.model.Product;
import java.time.Clock;
import java.time.ZoneOffset;
import java.util.Optional;

/**
 * The driven ports as Mockito mocks, plus the real {@link ProductEditor} on top of them: a service test
 * checks what the use case decides, without Spring or a database.
 */
final class Ports {

    final ProductRepositoryPort products = mock(ProductRepositoryPort.class);
    final CategoryRepositoryPort categories = mock(CategoryRepositoryPort.class);
    final ProductListPort productList = mock(ProductListPort.class);
    final ImageStoragePort images = mock(ImageStoragePort.class);
    final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    final ProductEditor editor = new ProductEditor(products, categories, images, POLICY, clock);
    final Category runningShoes = CatalogFixtures.runningShoes();

    Ports() {
        given(categories.findByPath(any())).willReturn(Optional.of(runningShoes));
        given(categories.findById(any())).willReturn(Optional.of(runningShoes));
        given(products.save(any())).willAnswer(call -> call.getArgument(0));
        given(images.publicUrl(any())).willAnswer(call -> "https://img.test/" + call.getArgument(0));
    }

    /** Puts {@code product} in the mocked store, as if an earlier request had saved it. */
    Product stored(Product product) {
        given(products.findById(product.id())).willReturn(Optional.of(product));
        return product;
    }

    static ProductDetailsInput details(String slug) {
        return new ProductDetailsInput(
                slug,
                "Giày chạy bộ Nhịp Run",
                "Đệm êm cho chạy dài.",
                "Vải lưới tái chế",
                "Giặt tay",
                "giay/chay-bo",
                "UNISEX",
                "Chạy bộ",
                null,
                false);
    }

    static PriceInput listPrice(long amount) {
        return new PriceInput(amount, null, null, null);
    }
}
