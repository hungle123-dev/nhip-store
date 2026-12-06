package com.fashionshop.inventory.domain.valueobject;

import com.fashionshop.inventory.domain.exception.InventoryErrorCode;
import com.fashionshop.inventory.domain.exception.InventoryException;
import com.fashionshop.inventory.domain.model.MovementReason;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/**
 * One change to the stock of a size, as the admin asked for it (INV-01 → INV-03). A signed amount, never a
 * new total: two people adjusting at once both count, and the ledger reads as a list of changes (INV-02).
 *
 * @param delta added to the stock on hand; negative takes stock away
 * @param note required for {@link MovementReason#OTHER}, optional otherwise; blank counts as none
 */
public record StockChange(
        int delta, MovementReason reason, @Nullable String note) {

    public static final int MAX_NOTE_LENGTH = 500;

    public StockChange {
        note = note == null || note.isBlank() ? null : note.strip();
        if (delta == 0) {
            throw invalid("Số thay đổi phải khác 0.", delta, reason);
        }
        if (reason == MovementReason.RECEIPT && delta < 0) {
            throw invalid("Nhập hàng chỉ cộng thêm tồn; để giảm tồn hãy chọn lý do khác.", delta, reason);
        }
        if (reason == MovementReason.OTHER && note == null) {
            throw new InventoryException(
                    InventoryErrorCode.NOTE_REQUIRED, "Lý do \"khác\" cần ghi chú.", Map.of("reason", reason.name()));
        }
        if (note != null && note.length() > MAX_NOTE_LENGTH) {
            throw new IllegalArgumentException("A note is at most " + MAX_NOTE_LENGTH + " characters");
        }
    }

    private static InventoryException invalid(String message, int delta, MovementReason reason) {
        return new InventoryException(
                InventoryErrorCode.INVALID_STOCK_CHANGE, message, Map.of("change", delta, "reason", reason.name()));
    }
}
