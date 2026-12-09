package com.fashionshop.catalog.application.service;

import static com.fashionshop.catalog.domain.CatalogFixtures.NOW;
import static com.fashionshop.catalog.domain.CatalogFixtures.draft;
import static com.fashionshop.catalog.domain.CatalogFixtures.variantId;
import static com.fashionshop.catalog.domain.CatalogFixtures.white;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import com.fashionshop.catalog.application.dto.AddSkuCommand;
import com.fashionshop.catalog.domain.exception.CatalogErrorCode;
import com.fashionshop.catalog.domain.exception.CatalogException;
import com.fashionshop.catalog.domain.model.Product;
import com.fashionshop.shared.domain.StaleVersionException;
import org.junit.jupiter.api.Test;

class AddSkuServiceTest {

    private static final String GTIN = "8930000000019";

    private final Ports ports = new Ports();
    private final AddSkuService service = new AddSkuService(ports.editor, ports.products, ports.clock);

    @Test
    void addsTheSizeWithACodeBuiltFromTheColourway() {
        var product = ports.stored(withWhite());

        var view =
                service.execute(new AddSkuCommand(product.id().value(), product.version(), "NR-WHT", "42", 42, GTIN));

        assertThat(view.variants().getFirst().skus())
                .singleElement()
                .satisfies(sku -> assertThat(sku.code()).isEqualTo("NR-WHT-42"));
    }

    @Test
    void aBarcodeAlreadyOnAnotherSizeIsRefused() {
        var product = ports.stored(withWhite());
        given(ports.products.existsByGtin(GTIN)).willReturn(true);

        assertThatThrownBy(() -> service.execute(
                        new AddSkuCommand(product.id().value(), product.version(), "NR-WHT", "42", 42, GTIN)))
                .isInstanceOfSatisfying(
                        CatalogException.class, e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.GTIN_TAKEN));
        then(ports.products).should(never()).save(any());
    }

    /** An outdated request is 412 whatever else is wrong with it: the admin must reload first. */
    @Test
    void GEN11_anOutdatedVersionWinsOverATakenBarcode() {
        var product = ports.stored(withWhite());
        given(ports.products.existsByGtin(GTIN)).willReturn(true);

        assertThatThrownBy(() -> service.execute(
                        new AddSkuCommand(product.id().value(), product.version() + 1, "NR-WHT", "42", 42, GTIN)))
                .isInstanceOf(StaleVersionException.class);
    }

    @Test
    void aColourwayCodeThatCannotExistIsNotFound() {
        var product = ports.stored(withWhite());

        assertThatThrownBy(() -> service.execute(
                        new AddSkuCommand(product.id().value(), product.version(), "not a code", "42", 42, null)))
                .isInstanceOfSatisfying(
                        CatalogException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.VARIANT_NOT_FOUND));
    }

    private static Product withWhite() {
        var product = draft();
        product.addVariant(variantId(), white("NR-WHT"), NOW);
        return product;
    }
}
