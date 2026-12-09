package com.fashionshop.catalog.application.service;

import static com.fashionshop.catalog.domain.CatalogFixtures.draft;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import com.fashionshop.catalog.application.dto.ProductListQuery;
import com.fashionshop.catalog.application.port.driven.ProductListPort.Criteria;
import com.fashionshop.catalog.domain.exception.CatalogErrorCode;
import com.fashionshop.catalog.domain.exception.CatalogException;
import com.fashionshop.catalog.domain.model.ProductStatus;
import com.fashionshop.shared.application.Page;
import com.fashionshop.shared.application.PageRequest;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProductQueryServiceTest {

    private final Ports ports = new Ports();
    private final ProductQueryService service = new ProductQueryService(ports.editor, ports.productList);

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
                .isInstanceOfSatisfying(
                        CatalogException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.PRODUCT_NOT_FOUND));
    }

    @Test
    void CAT28_listPassesStatusesAsDomainValuesAndTrimsTheSearch() {
        given(ports.productList.list(any())).willReturn(new Page<>(List.of(), 2, 10, 0));

        var page = service.listProducts(
                new ProductListQuery(new PageRequest(2, 10), Set.of("DRAFT", "ARCHIVED"), "  giay  "));

        verify(ports.productList)
                .list(new Criteria(
                        Set.of(ProductStatus.DRAFT, ProductStatus.ARCHIVED), "giay", new PageRequest(2, 10)));
        assertThat(page.number()).isEqualTo(2);
    }

    @Test
    void CAT29_aBlankSearchIsNoSearch() {
        given(ports.productList.list(any())).willReturn(new Page<>(List.of(), 1, 24, 0));

        service.listProducts(new ProductListQuery(new PageRequest(1, 24), Set.of(), "   "));

        verify(ports.productList).list(new Criteria(Set.of(), null, new PageRequest(1, 24)));
    }
}
