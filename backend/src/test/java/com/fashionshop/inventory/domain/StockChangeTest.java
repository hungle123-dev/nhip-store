package com.fashionshop.inventory.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fashionshop.inventory.domain.exception.InventoryErrorCode;
import com.fashionshop.inventory.domain.exception.InventoryException;
import com.fashionshop.inventory.domain.model.MovementReason;
import com.fashionshop.inventory.domain.valueobject.StockChange;
import com.fashionshop.inventory.domain.valueobject.StockLevel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

/** INV-01 → INV-03: what a single stock change may be, before any stock is looked at. */
class StockChangeTest {

    @Test
    void INV01_aReceiptAddsStock() {
        var change = new StockChange(12, MovementReason.RECEIPT, null);

        assertThat(change.delta()).isEqualTo(12);
        assertThat(change.note()).isNull();
    }

    /** INV-02: an adjustment may go either way, and a note is optional for a named reason. */
    @ParameterizedTest
    @EnumSource(
            value = MovementReason.class,
            names = {"STOCKTAKE", "DAMAGED", "RETURNED"})
    void INV02_anAdjustmentMayAddOrTakeAway(MovementReason reason) {
        assertThat(new StockChange(-3, reason, null).delta()).isEqualTo(-3);
        assertThat(new StockChange(2, reason, "  ").note()).isNull();
    }

    @Test
    void INV02_aChangeOfZeroIsRefused() {
        assertRefused(
                () -> new StockChange(0, MovementReason.STOCKTAKE, null), InventoryErrorCode.INVALID_STOCK_CHANGE);
    }

    @Test
    void INV03_aReceiptNeverTakesStockAway() {
        assertRefused(() -> new StockChange(-1, MovementReason.RECEIPT, null), InventoryErrorCode.INVALID_STOCK_CHANGE);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void INV03_otherNeedsANote(String blank) {
        assertRefused(() -> new StockChange(-1, MovementReason.OTHER, null), InventoryErrorCode.NOTE_REQUIRED);
        assertRefused(() -> new StockChange(-1, MovementReason.OTHER, blank), InventoryErrorCode.NOTE_REQUIRED);
    }

    @Test
    void INV03_otherWithANoteIsAccepted() {
        var change = new StockChange(-1, MovementReason.OTHER, "  Mẫu trưng bày  ");

        assertThat(change.note()).isEqualTo("Mẫu trưng bày");
    }

    @Test
    void INV09_availableIsOnHandMinusReserved() {
        assertThat(new StockLevel(10, 4).available()).isEqualTo(6);
        assertThatThrownBy(() -> new StockLevel(3, 4)).isInstanceOf(IllegalArgumentException.class);
    }

    private static void assertRefused(Runnable create, InventoryErrorCode code) {
        assertThatThrownBy(create::run)
                .isInstanceOfSatisfying(
                        InventoryException.class, e -> assertThat(e.errorCode()).isEqualTo(code));
    }
}
