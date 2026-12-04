package com.fashionshop.shared.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class MoneyTest {

    @Test
    void BR01_moneyIsWholeNonNegativeDong() {
        assertThatThrownBy(() -> Money.of(-1)).isInstanceOf(IllegalArgumentException.class);
        assertThat(Money.of(2_900_000)).hasToString("2900000 VND");
    }

    @Test
    void arithmetic() {
        assertThat(Money.of(1_290_000).times(2).plus(Money.of(30_000))).isEqualTo(Money.of(2_610_000));
        assertThat(Money.of(500_000).minus(Money.of(200_000))).isEqualTo(Money.of(300_000));
    }

    @Test
    void minusFailsWhenResultWouldBeNegative() {
        assertThatThrownBy(() -> Money.of(100).minus(Money.of(101))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void BR03_totalNeverGoesBelowZero() {
        assertThat(Money.of(100_000).minusOrZero(Money.of(150_000))).isEqualTo(Money.ZERO);
    }

    @Test
    void overflowIsAnErrorNotAWrapAround() {
        assertThatThrownBy(() -> Money.of(Long.MAX_VALUE).plus(Money.of(1))).isInstanceOf(ArithmeticException.class);
    }

    @Test
    void comparison() {
        assertThat(Money.of(1).isLessThan(Money.of(2))).isTrue();
        assertThat(Money.of(2).isGreaterThan(Money.of(1))).isTrue();
        assertThat(Money.ZERO.isZero()).isTrue();
    }
}
