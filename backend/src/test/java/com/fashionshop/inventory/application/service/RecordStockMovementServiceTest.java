package com.fashionshop.inventory.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

import com.fashionshop.catalog.CatalogApi;
import com.fashionshop.inventory.application.dto.RecordStockMovementCommand;
import com.fashionshop.inventory.application.dto.StockMovementView;
import com.fashionshop.inventory.application.port.driven.StockRepositoryPort;
import com.fashionshop.inventory.domain.exception.InventoryErrorCode;
import com.fashionshop.inventory.domain.exception.InventoryException;
import com.fashionshop.inventory.domain.model.MovementReason;
import com.fashionshop.inventory.domain.model.StockMovement;
import com.fashionshop.inventory.domain.valueobject.StockLevel;
import com.fashionshop.shared.application.IdempotencyPort;
import com.fashionshop.shared.application.IdempotentRequest;
import com.fashionshop.shared.domain.SkuId;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class RecordStockMovementServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-06T03:00:00Z");
    private static final SkuId SKU = new SkuId(UUID.randomUUID());

    private static final UUID KEY = UUID.fromString("0190a3c4-7b2e-7c1d-9e8f-123456789abc");

    private final CatalogApi catalog = mock(CatalogApi.class);
    private final StockRepositoryPort stock = mock(StockRepositoryPort.class);
    /** Real {@code once}; {@code claim} answers "first time" unless a test says otherwise. */
    private final IdempotencyPort idempotency = mock(IdempotencyPort.class, CALLS_REAL_METHODS);

    private final RecordStockMovementService service =
            new RecordStockMovementService(catalog, stock, idempotency, Clock.fixed(NOW, ZoneOffset.UTC));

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

        assertThatThrownBy(() ->
                        service.execute(new RecordStockMovementCommand("NOPE-42", 0, "OTHER", null, "staff", KEY)))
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

        assertThatThrownBy(() -> service.execute(command(-1, "OTHER", null)))
                .isInstanceOfSatisfying(
                        InventoryException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(InventoryErrorCode.NOTE_REQUIRED));
        then(stock).should(never()).apply(any());
    }

    /** The work and its result are stored under the key, so the next retry can be answered without it. */
    @Test
    void INV07_aFirstRequestDoesTheWorkAndKeepsTheAnswerUnderTheKey() {
        given(catalog.findByCode("RN1024-WHT-42")).willReturn(Optional.of(SKU));
        given(stock.apply(any())).willReturn(Optional.of(new StockLevel(5, 0)));

        var view = service.execute(command(5, "RECEIPT", null));

        var request = ArgumentCaptor.forClass(IdempotentRequest.class);
        then(idempotency).should().complete(request.capture(), eq(view));
        assertThat(request.getValue().scope()).isEqualTo("staff");
        assertThat(request.getValue().key()).isEqualTo(KEY);
    }

    @Test
    void INV07_aRetryGetsTheFirstAnswerAndChangesNothingAgain() {
        var first =
                new StockMovementView(UUID.randomUUID(), "RN1024-WHT-42", 5, "RECEIPT", null, "staff", NOW, 5, 0, 5);
        given(idempotency.claim(any(), eq(StockMovementView.class))).willReturn(Optional.of(first));

        var view = service.execute(command(5, "RECEIPT", null));

        assertThat(view).isEqualTo(first);
        then(stock).should(never()).apply(any());
        then(catalog).should(never()).findByCode(any());
        then(idempotency).should(never()).complete(any(), any());
    }

    /** Every field that changes the outcome is in the fingerprint; leaving one out is the trap of the card. */
    @Test
    void INV07_theSameKeyWithAnyOtherFieldIsAnotherRequest() {
        var seen = new ArrayList<String>();
        given(idempotency.claim(any(), any())).willAnswer(call -> {
            seen.add(call.<IdempotentRequest>getArgument(0).fingerprint());
            return Optional.of(new StockMovementView(
                    UUID.randomUUID(), "RN1024-WHT-42", 5, "RECEIPT", null, "staff", NOW, 5, 0, 5));
        });

        service.execute(command(5, "RECEIPT", null));
        service.execute(command(5, "RECEIPT", null));
        service.execute(new RecordStockMovementCommand("RN1024-WHT-43", 5, "RECEIPT", null, "staff", KEY));
        service.execute(command(6, "RECEIPT", null));
        service.execute(command(5, "STOCKTAKE", null));
        service.execute(command(5, "RECEIPT", "Lô 2"));

        assertThat(seen.get(1)).isEqualTo(seen.get(0));
        assertThat(seen.subList(1, seen.size())).doesNotHaveDuplicates();
    }

    private static RecordStockMovementCommand command(int change, String reason, String note) {
        return new RecordStockMovementCommand("RN1024-WHT-42", change, reason, note, "staff", KEY);
    }
}
