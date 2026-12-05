package com.fashionshop.catalog.application.service;

import static com.fashionshop.catalog.domain.CatalogFixtures.draft;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import com.fashionshop.catalog.application.dto.AddVariantCommand;
import com.fashionshop.catalog.application.dto.PriceInput;
import com.fashionshop.catalog.domain.exception.CatalogErrorCode;
import com.fashionshop.catalog.domain.exception.CatalogRuleViolationException;
import com.fashionshop.catalog.domain.exception.IdentifierTakenException;
import com.fashionshop.catalog.domain.valueobject.VariantCode;
import com.fashionshop.shared.domain.StaleVersionException;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AddVariantServiceTest {

    private final Ports ports = new Ports();
    private final AddVariantService service = new AddVariantService(ports.editor, ports.products, ports.clock);

    @Test
    void addsTheColourwayWithItsPrice() {
        var product = ports.stored(draft());

        var view = service.execute(command(product.id().value(), Ports.listPrice(2_900_000)));

        assertThat(view.variants()).singleElement().satisfies(v -> {
            assertThat(v.code()).isEqualTo("NR-WHT");
            assertThat(v.price().listPrice()).isEqualTo(2_900_000);
        });
    }

    @Test
    void aCodeUsedByAnyProductIsRefused() {
        var product = ports.stored(draft());
        given(ports.products.existsByVariantCode(new VariantCode("NR-WHT"))).willReturn(true);

        assertThatThrownBy(() -> service.execute(command(product.id().value(), Ports.listPrice(2_900_000))))
                .isInstanceOfSatisfying(
                        IdentifierTakenException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.VARIANT_CODE_TAKEN));
        then(ports.products).should(never()).save(any());
    }

    @Test
    void BR02_aSalePriceAboveTheListPriceIsRefusedBeforeLoading() {
        var unknownProduct = UUID.randomUUID();
        var price = new PriceInput(1_000_000, 1_200_000L, null, null);

        assertThatThrownBy(() -> service.execute(command(unknownProduct, price)))
                .isInstanceOfSatisfying(
                        CatalogRuleViolationException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.INVALID_PRICE));
        then(ports.products).should(never()).findById(any());
    }

    /** An outdated request is 412 whatever else is wrong with it: the admin must reload first. */
    @Test
    void GEN11_anOutdatedVersionWinsOverATakenCode() {
        var product = ports.stored(draft());
        given(ports.products.existsByVariantCode(new VariantCode("NR-WHT"))).willReturn(true);
        var outdated = new AddVariantCommand(
                product.id().value(), product.version() + 1, "NR-WHT", "Trắng", "WHITE", Ports.listPrice(2_900_000));

        assertThatThrownBy(() -> service.execute(outdated)).isInstanceOf(StaleVersionException.class);
    }

    private static AddVariantCommand command(UUID productId, PriceInput price) {
        return new AddVariantCommand(productId, 0, "NR-WHT", "Trắng", "WHITE", price);
    }
}
