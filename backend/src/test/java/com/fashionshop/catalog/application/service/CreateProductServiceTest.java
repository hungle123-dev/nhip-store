package com.fashionshop.catalog.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import com.fashionshop.catalog.application.dto.CreateProductCommand;
import com.fashionshop.catalog.domain.exception.CatalogErrorCode;
import com.fashionshop.catalog.domain.exception.CatalogRuleViolationException;
import com.fashionshop.catalog.domain.exception.IdentifierTakenException;
import com.fashionshop.catalog.domain.model.ProductStatus;
import com.fashionshop.catalog.domain.valueobject.Slug;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class CreateProductServiceTest {

    private final Ports ports = new Ports();
    private final CreateProductService service = new CreateProductService(ports.editor, ports.products, ports.clock);

    @Test
    void createsADraftWithThePolicyLimitWhenNoneIsGiven() {
        var view = service.execute(new CreateProductCommand(Ports.details("nhip-run")));

        assertThat(view.status()).isEqualTo(ProductStatus.DRAFT.name());
        assertThat(view.maxQuantityPerOrder()).isEqualTo(5);
        assertThat(view.category().path()).isEqualTo("giay/chay-bo");
        then(ports.products).should().save(any());
    }

    @Test
    void aTakenSlugIsRefusedBeforeAnythingIsSaved() {
        given(ports.products.existsBySlug(new Slug("nhip-run"))).willReturn(true);

        assertThatThrownBy(() -> service.execute(new CreateProductCommand(Ports.details("nhip-run"))))
                .isInstanceOfSatisfying(
                        IdentifierTakenException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.SLUG_TAKEN));
        then(ports.products).should(never()).save(any());
    }

    @Test
    void anUnknownCategoryIsARuleViolation() {
        given(ports.categories.findByPath(any())).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(new CreateProductCommand(Ports.details("nhip-run"))))
                .isInstanceOfSatisfying(
                        CatalogRuleViolationException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.CATEGORY_NOT_FOUND));
        then(ports.products).should(never()).save(any());
    }
}
