package com.fashionshop.inventory.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

import com.fashionshop.catalog.CatalogApi;
import com.fashionshop.catalog.SkuLabel;
import com.fashionshop.inventory.application.dto.SizeAvailabilityView;
import com.fashionshop.inventory.application.port.driven.StockReadPort;
import com.fashionshop.inventory.domain.exception.InventoryErrorCode;
import com.fashionshop.inventory.domain.exception.InventoryException;
import com.fashionshop.inventory.domain.valueobject.CustomerLowStockThreshold;
import com.fashionshop.inventory.domain.valueobject.StockLevel;
import com.fashionshop.shared.domain.SkuId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AvailabilityQueryServiceTest {

    private static final String VARIANT = "RN1024-WHT";

    private final CatalogApi catalog = mock(CatalogApi.class);
    private final StockReadPort stock = mock(StockReadPort.class);
    private final AvailabilityQueryService service =
            new AvailabilityQueryService(catalog, stock, new CustomerLowStockThreshold(3));

    /** The catalog's order is kept, and a size with no stock row is out of stock, not left out. */
    @Test
    void INV11_eachSizeGetsAStatusInTheCatalogsOrder() {
        var s41 = size("41");
        var s42 = size("42");
        var s43 = size("43");
        given(catalog.sizesOnSale(VARIANT)).willReturn(List.of(s41, s42, s43));
        given(stock.levels(List.of(s41.id(), s42.id(), s43.id())))
                .willReturn(Map.of(s41.id(), new StockLevel(9, 0), s42.id(), new StockLevel(5, 2)));

        var view = service.getAvailability(VARIANT);

        assertThat(view.variantCode()).isEqualTo(VARIANT);
        assertThat(view.sizes())
                .extracting(SizeAvailabilityView::size, SizeAvailabilityView::status)
                .containsExactly(tuple("41", "IN_STOCK"), tuple("42", "LOW_STOCK"), tuple("43", "OUT_OF_STOCK"));
    }

    /** The threshold comes from configuration, not from the code (BR-25 ⚙3). */
    @Test
    void INV11_theThresholdIsTheConfiguredOne() {
        var s42 = size("42");
        given(catalog.sizesOnSale(VARIANT)).willReturn(List.of(s42));
        given(stock.levels(any())).willReturn(Map.of(s42.id(), new StockLevel(5, 0)));
        var strict = new AvailabilityQueryService(catalog, stock, new CustomerLowStockThreshold(5));

        assertThat(strict.getAvailability(VARIANT).sizes().getFirst().status()).isEqualTo("LOW_STOCK");
        assertThat(service.getAvailability(VARIANT).sizes().getFirst().status()).isEqualTo("IN_STOCK");
    }

    /** Draft, archived and unknown all reach here as "no size on sale"; stock is not read. */
    @Test
    void INV11_aColourwayWithNoSizeOnSaleIs404() {
        given(catalog.sizesOnSale(VARIANT)).willReturn(List.of());

        assertThatThrownBy(() -> service.getAvailability(VARIANT))
                .isInstanceOfSatisfying(
                        InventoryException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(InventoryErrorCode.VARIANT_NOT_FOUND));
        then(stock).should(never()).levels(any());
    }

    private static SkuLabel size(String size) {
        return new SkuLabel(new SkuId(UUID.randomUUID()), VARIANT + "-" + size, "Nhịp Run", "Trắng", size);
    }
}
