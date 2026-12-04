package com.fashionshop.catalog.application.service;

import static com.fashionshop.catalog.domain.CatalogFixtures.draft;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fashionshop.catalog.domain.exception.CatalogItemNotFoundException;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProductQueryServiceTest {

    private final Ports ports = new Ports();
    private final ProductQueryService service = new ProductQueryService(ports.editor);

    @Test
    void returnsTheProductWithItsCategoryAndVersion() {
        var product = ports.stored(draft());

        var view = service.getProduct(product.id().value());

        assertThat(view.id()).isEqualTo(product.id().value());
        assertThat(view.version()).isZero();
        assertThat(view.category().name()).isEqualTo("Chạy bộ");
    }

    @Test
    void anUnknownProductIsNotFound() {
        assertThatThrownBy(() -> service.getProduct(UUID.randomUUID()))
                .isInstanceOf(CatalogItemNotFoundException.class);
    }
}
