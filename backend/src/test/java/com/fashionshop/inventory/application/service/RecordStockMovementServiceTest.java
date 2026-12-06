package com.fashionshop.inventory.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

import com.fashionshop.catalog.CatalogApi;
import com.fashionshop.inventory.application.dto.RecordStockMovementCommand;
import com.fashionshop.inventory.application.port.driven.StockRepositoryPort;
import com.fashionshop.inventory.domain.exception.InventoryErrorCode;
import com.fashionshop.inventory.domain.exception.InventoryException;
import com.fashionshop.inventory.domain.model.MovementReason;
import com.fashionshop.inventory.domain.model.StockMovement;
import com.fashionshop.inventory.domain.valueobject.StockLevel;
import com.fashionshop.shared.domain.SkuId;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class RecordStockMovementServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-06T03:00:00Z");
    private static final SkuId SKU = new SkuId(UUID.randomUUID());

    private final CatalogApi catalog = mock(CatalogApi.class);
    private final StockRepositoryPort stock = mock(StockRepositoryPort.class);
    private final RecordStockMovementService service =
            new RecordStockMovementService(catalog, stock, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void INV05_writesWhoWhatWhyAndWhenAndAnswersTheNewStock() {
        given(catalog.findByCode("RN1024-WHT-42")).willReturn(Optional.of(SKU));
        given(stock.apply(any())).willReturn(Optional.of(new StockLevel(15, 2)));

        var view = service.execute(command(5, "RECEIPT", "Lô tháng 12"));

        var movement = ArgumentCaptor.forClass(StockMovement.class);
        then(stock).should().apply(movement.capture());
        assertThat(movement.getValue().sku()).isEqualTo(SKU);
        assertThat(movement.getValue().change().delta()).isEqualTo(5);
        assertThat(movement.getValue().change().reason()).isEqualTo(MovementReason.RECEIPT);
        assertThat(movement.getValue().actor()).isEqualTo("staff");
        assertThat(movement.getValue().at()).isEqualTo(NOW);
        assertThat(view.id()).isEqualTo(movement.getValue().id());
        assertThat(view.onHand()).isEqualTo(15);
        assertThat(view.available()).isEqualTo(13);
    }

    /** The size in the URL is checked before the body: an unknown size is 404 whatever the change. */
    @Test
    void INV08_anUnknownSizeIs404AndNothingIsWritten() {
        given(catalog.findByCode("NOPE-42")).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(new RecordStockMovementCommand("NOPE-42", 0, "OTHER", null, "staff")))
                .isInstanceOfSatisfying(
                        InventoryException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(InventoryErrorCode.SKU_NOT_FOUND));
        then(stock).should(never()).apply(any());
    }

    @Test
    void INV04_aRefusedUpdateBecomesStockBelowReserved() {
        given(catalog.findByCode("RN1024-WHT-42")).willReturn(Optional.of(SKU));
        given(stock.apply(any())).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(command(-9, "DAMAGED", null)))
                .isInstanceOfSatisfying(InventoryException.class, e -> {
                    assertThat(e.errorCode()).isEqualTo(InventoryErrorCode.STOCK_BELOW_RESERVED);
                    assertThat(e.arguments())
                            .containsEntry("sku", "RN1024-WHT-42")
                            .containsEntry("change", -9);
                });
    }

    @Test
    void INV03_aBrokenRuleNeverReachesStorage() {
        given(catalog.findByCode("RN1024-WHT-42")).willReturn(Optional.of(SKU));

        assertThatThrownBy(() -> service.execute(command(-1, "OTHER", null))).isInstanceOf(InventoryException.class);
        then(stock).should(never()).apply(any());
    }

    private static RecordStockMovementCommand command(int change, String reason, String note) {
        return new RecordStockMovementCommand("RN1024-WHT-42", change, reason, note, "staff");
    }
}
