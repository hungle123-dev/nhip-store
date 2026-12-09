package com.fashionshop.catalog.domain.valueobject;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fashionshop.catalog.domain.exception.CatalogErrorCode;
import com.fashionshop.catalog.domain.exception.CatalogException;
import com.fashionshop.shared.domain.Money;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class VariantPriceTest {

    private static final Money LIST = Money.of(2_900_000);
    private static final Money SALE = Money.of(2_030_000);
    private static final Instant START = Instant.parse("2026-12-10T00:00:00Z");
    private static final Instant END = Instant.parse("2026-12-13T00:00:00Z");

    @Test
    void BR02_withoutSaleTheListPriceApplies() {
        var price = VariantPrice.listOnly(LIST);

        assertThat(price.currentPrice(START)).isEqualTo(LIST);
        assertThat(price.isOnSale(START)).isFalse();
        assertThat(price.discountPercent(START)).isZero();
    }

    @Test
    void BR02_saleWithoutWindowAppliesAtAnyTime() {
        var price = new VariantPrice(LIST, SALE, null, null);

        assertThat(price.currentPrice(Instant.EPOCH)).isEqualTo(SALE);
        assertThat(price.discountPercent(Instant.EPOCH)).isEqualTo(30);
    }

    @ParameterizedTest(name = "at {0} the price is {1}")
    @CsvSource({
        "2026-12-09T23:59:59.999Z, 2900000", // just before the start
        "2026-12-10T00:00:00Z,     2030000", // start is inclusive
        "2026-12-12T23:59:59.999Z, 2030000",
        "2026-12-13T00:00:00Z,     2900000", // end is exclusive
    })
    void BR02_saleAppliesOnlyInsideItsWindow(Instant now, long expected) {
        var price = new VariantPrice(LIST, SALE, START, END);

        assertThat(price.currentPrice(now)).isEqualTo(Money.of(expected));
    }

    @Test
    void BR02_openEndedWindowsWork() {
        var startsOnly = new VariantPrice(LIST, SALE, START, null);
        var endsOnly = new VariantPrice(LIST, SALE, null, END);

        assertThat(startsOnly.currentPrice(START.minusSeconds(1))).isEqualTo(LIST);
        assertThat(startsOnly.currentPrice(END.plusSeconds(86_400 * 365))).isEqualTo(SALE);
        assertThat(endsOnly.currentPrice(Instant.EPOCH)).isEqualTo(SALE);
        assertThat(endsOnly.currentPrice(END)).isEqualTo(LIST);
    }

    @Test
    void BR02_discountPercentIsRoundedDown() {
        // (2_900_000 - 2_000_001) / 2_900_000 = 31.03…% → 31, never 32
        var price = new VariantPrice(LIST, Money.of(2_000_001), null, null);

        assertThat(price.discountPercent(START)).isEqualTo(31);
    }

    @ParameterizedTest(name = "sale {0} with list 2900000 is rejected")
    @CsvSource({"2900000", "3000000", "0"})
    void BR02_salePriceMustBePositiveAndBelowListPrice(long sale) {
        assertThatThrownBy(() -> new VariantPrice(LIST, Money.of(sale), null, null))
                .isInstanceOfSatisfying(
                        CatalogException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.INVALID_PRICE));
    }

    @Test
    void listPriceMustBePositive() {
        assertThatThrownBy(() -> VariantPrice.listOnly(Money.ZERO))
                .isInstanceOfSatisfying(
                        CatalogException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.INVALID_PRICE));
    }

    @Test
    void BR02_windowMustEndAfterItStarts() {
        assertThatThrownBy(() -> new VariantPrice(LIST, SALE, END, START))
                .isInstanceOfSatisfying(
                        CatalogException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.INVALID_SALE_WINDOW));
        assertThatThrownBy(() -> new VariantPrice(LIST, SALE, START, START))
                .isInstanceOfSatisfying(
                        CatalogException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.INVALID_SALE_WINDOW));
    }

    @Test
    void windowWithoutSalePriceIsRejected() {
        assertThatThrownBy(() -> new VariantPrice(LIST, null, START, END))
                .isInstanceOfSatisfying(
                        CatalogException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.INVALID_SALE_WINDOW));
    }
}
