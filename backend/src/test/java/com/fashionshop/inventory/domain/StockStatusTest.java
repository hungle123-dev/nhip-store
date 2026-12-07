package com.fashionshop.inventory.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fashionshop.inventory.domain.model.StockStatus;
import com.fashionshop.inventory.domain.valueobject.CustomerLowStockThreshold;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** INV-11: what the shop says about a size, from what is available and the threshold BR-25 ⚙3. */
class StockStatusTest {

    /** The boundaries on both sides of each edge: 0 | 1 and 3 | 4 (lesson G5.01 5.4). */
    @ParameterizedTest(name = "{0} available → {1}")
    @CsvSource({"-2, OUT_OF_STOCK", "0, OUT_OF_STOCK", "1, LOW_STOCK", "3, LOW_STOCK", "4, IN_STOCK", "50, IN_STOCK"})
    void INV11_theStatusFollowsTheAvailableCount(int available, StockStatus expected) {
        assertThat(StockStatus.of(available, 3)).isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void INV11_theCustomerThresholdIsAtLeastOne(int value) {
        assertThatThrownBy(() -> new CustomerLowStockThreshold(value)).isInstanceOf(IllegalArgumentException.class);
    }
}
