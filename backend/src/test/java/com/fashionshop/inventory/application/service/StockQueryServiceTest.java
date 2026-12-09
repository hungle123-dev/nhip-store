package com.fashionshop.inventory.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

import com.fashionshop.catalog.CatalogApi;
import com.fashionshop.catalog.SkuLabel;
import com.fashionshop.inventory.application.dto.LedgerCursor;
import com.fashionshop.inventory.application.dto.LedgerLineView;
import com.fashionshop.inventory.application.dto.LedgerQuery;
import com.fashionshop.inventory.application.dto.LowStockQuery;
import com.fashionshop.inventory.application.port.driven.StockReadPort;
import com.fashionshop.inventory.application.port.driven.StockReadPort.LowStockRow;
import com.fashionshop.inventory.domain.exception.InventoryErrorCode;
import com.fashionshop.inventory.domain.exception.InventoryException;
import com.fashionshop.inventory.domain.valueobject.LowStockThreshold;
import com.fashionshop.inventory.domain.valueobject.StockLevel;
import com.fashionshop.shared.application.Page;
import com.fashionshop.shared.application.PageRequest;
import com.fashionshop.shared.domain.SkuId;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class StockQueryServiceTest {

    private static final SkuId SKU = new SkuId(UUID.randomUUID());
    private static final String CODE = "RN1024-WHT-42";

    private final CatalogApi catalog = mock(CatalogApi.class);
    private final StockReadPort stock = mock(StockReadPort.class);
    private final StockQueryService service = new StockQueryService(catalog, stock, new LowStockThreshold(5));

    @Test
    void INV09_answersOnHandReservedAndAvailable() {
        given(catalog.findByCode(CODE)).willReturn(Optional.of(SKU));
        given(stock.level(SKU)).willReturn(Optional.of(new StockLevel(15, 4)));

        var level = service.getLevel(CODE);

        assertThat(level.onHand()).isEqualTo(15);
        assertThat(level.reserved()).isEqualTo(4);
        assertThat(level.available()).isEqualTo(11);
    }

    /** SRS 4.1: a size never received has nothing on hand; it is not "not found". */
    @Test
    void INV09_aSizeNeverReceivedHasNothing() {
        given(catalog.findByCode(CODE)).willReturn(Optional.of(SKU));

        var level = service.getLevel(CODE);

        assertThat(level.onHand()).isZero();
        assertThat(level.available()).isZero();
    }

    @Test
    void INV09_aCodeTheCatalogDoesNotKnowIs404() {
        assertThatThrownBy(() -> service.listMovements(new LedgerQuery("NOPE-42", null, 20)))
                .isInstanceOfSatisfying(
                        InventoryException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(InventoryErrorCode.SKU_NOT_FOUND));
        then(stock).should(never()).ledger(any(), any(), anyInt());
    }

    /** One line more than asked means there is a next page, and it starts after the last line shown. */
    @Test
    void INV09_aFullPagePointsAfterItsLastLine() {
        given(catalog.findByCode(CODE)).willReturn(Optional.of(SKU));
        var lines = lines(3);
        given(stock.ledger(SKU, null, 3)).willReturn(lines);

        var page = service.listMovements(new LedgerQuery(CODE, null, 2));

        assertThat(page.lines()).containsExactlyElementsOf(lines.subList(0, 2));
        assertThat(page.next()).isEqualTo(lines.get(1).position());
    }

    @Test
    void INV09_theLastPageHasNoNext() {
        given(catalog.findByCode(CODE)).willReturn(Optional.of(SKU));
        var after = new LedgerCursor(Instant.parse("2026-12-07T03:00:00Z"), UUID.randomUUID());
        given(stock.ledger(SKU, after, 3)).willReturn(lines(2));

        var page = service.listMovements(new LedgerQuery(CODE, after, 2));

        assertThat(page.lines()).hasSize(2);
        assertThat(page.next()).isNull();
    }

    @Test
    void INV09_aLimitOutOfRangeIsClamped() {
        given(catalog.findByCode(CODE)).willReturn(Optional.of(SKU));

        service.listMovements(new LedgerQuery(CODE, null, 5000));
        service.listMovements(new LedgerQuery(CODE, null, 0));

        then(stock).should().ledger(eq(SKU), any(), eq(LedgerQuery.MAX_LIMIT + 1));
        then(stock).should().ledger(eq(SKU), any(), eq(LedgerQuery.DEFAULT_LIMIT + 1));
    }

    /** The threshold comes from configuration (BR-25 ⚙5), not from the code. */
    @Test
    void INV10_asksForSizesAtOrBelowTheConfiguredThreshold() {
        var strict = new StockQueryService(catalog, stock, new LowStockThreshold(3));
        given(stock.lowStock(3, new PageRequest(2, 10))).willReturn(new Page<>(List.of(), 2, 10, 0));

        strict.listLowStock(new LowStockQuery(new PageRequest(2, 10)));

        then(stock).should().lowStock(3, new PageRequest(2, 10));
    }

    /** One catalog call names the whole page: 24 rows must not mean 24 calls (N+1). */
    @Test
    void INV10_theCatalogNamesAWholePageInOneCall() {
        var a = new SkuId(UUID.randomUUID());
        var b = new SkuId(UUID.randomUUID());
        given(stock.lowStock(5, new PageRequest(1, 24)))
                .willReturn(new Page<>(
                        List.of(new LowStockRow(a, new StockLevel(1, 0)), new LowStockRow(b, new StockLevel(4, 1))),
                        1,
                        24,
                        2));
        given(catalog.describe(List.of(a, b)))
                .willReturn(Map.of(
                        a, new SkuLabel(a, "RN1024-WHT-42", "Nhịp Run", "Trắng", "42"),
                        b, new SkuLabel(b, "RN1024-WHT-43", "Nhịp Run", "Trắng", "43")));

        var page = service.listLowStock(new LowStockQuery(new PageRequest(1, 24)));

        then(catalog).should().describe(List.of(a, b));
        then(catalog).should(never()).findByCode(any());
        assertThat(page.items()).extracting(v -> v.skuCode()).containsExactly("RN1024-WHT-42", "RN1024-WHT-43");
        assertThat(page.items().get(1).available()).isEqualTo(3);
        assertThat(page.totalItems()).isEqualTo(2);
    }

    /** ADR-0013: a size removed from the catalog after it was received stays listed, without a name. */
    @Test
    void INV10_aSizeTheCatalogNoLongerHasIsListedWithoutALabel() {
        var orphan = new SkuId(UUID.randomUUID());
        given(stock.lowStock(5, new PageRequest(1, 24)))
                .willReturn(new Page<>(List.of(new LowStockRow(orphan, new StockLevel(2, 0))), 1, 24, 1));
        given(catalog.describe(any())).willReturn(Map.of());

        var row = service.listLowStock(new LowStockQuery(new PageRequest(1, 24)))
                .items()
                .getFirst();

        assertThat(row.skuCode()).isNull();
        assertThat(row.available()).isEqualTo(2);
    }

    private static List<LedgerLineView> lines(int count) {
        return IntStream.range(0, count)
                .mapToObj(i -> new LedgerLineView(
                        UUID.randomUUID(),
                        1,
                        10 - i,
                        "RECEIPT",
                        null,
                        "kho1",
                        Instant.parse("2026-12-07T03:00:00Z").minusSeconds(i)))
                .toList();
    }
}
