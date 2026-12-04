package com.fashionshop.catalog.application.service;

import static com.fashionshop.catalog.domain.CatalogFixtures.draft;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import com.fashionshop.catalog.application.dto.UpdateProductDetailsCommand;
import com.fashionshop.catalog.domain.exception.CatalogErrorCode;
import com.fashionshop.catalog.domain.exception.IdentifierTakenException;
import com.fashionshop.catalog.domain.valueobject.Slug;
import com.fashionshop.shared.domain.StaleVersionException;
import org.junit.jupiter.api.Test;

class UpdateProductDetailsServiceTest {

    private final Ports ports = new Ports();
    private final UpdateProductDetailsService service =
            new UpdateProductDetailsService(ports.editor, ports.products, ports.clock);

    @Test
    void keepingTheSameSlugDoesNotCountAsTaken() {
        var product = ports.stored(draft());
        given(ports.products.existsBySlug(product.slug())).willReturn(true);

        var view = service.execute(new UpdateProductDetailsCommand(product.id().value(), 0, Ports.details("nhip-run")));

        assertThat(view.slug()).isEqualTo("nhip-run");
    }

    @Test
    void movingToASlugAnotherProductUsesIsRefused() {
        var product = ports.stored(draft());
        given(ports.products.existsBySlug(new Slug("nhip-trail"))).willReturn(true);

        assertThatThrownBy(() -> service.execute(
                        new UpdateProductDetailsCommand(product.id().value(), 0, Ports.details("nhip-trail"))))
                .isInstanceOfSatisfying(
                        IdentifierTakenException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.SLUG_TAKEN));
        then(ports.products).should(never()).save(any());
    }

    @Test
    void anEditOfAnOlderVersionIsRefused() {
        var product = ports.stored(draft());

        assertThatThrownBy(() -> service.execute(
                        new UpdateProductDetailsCommand(product.id().value(), 3, Ports.details("nhip-run"))))
                .isInstanceOf(StaleVersionException.class);
        then(ports.products).should(never()).save(any());
    }
}
