package com.fashionshop.inventory.domain.exception;

import com.fashionshop.shared.domain.DomainException;
import java.util.Map;

/** A stock change the rules refuse, or a size the catalog does not know; the code says which. */
public class InventoryException extends DomainException {

    private static final long serialVersionUID = 1L;

    public InventoryException(InventoryErrorCode error, String message, Map<String, Object> arguments) {
        super(error, message, arguments);
    }

    public static InventoryException skuNotFound(String skuCode) {
        return new InventoryException(
                InventoryErrorCode.SKU_NOT_FOUND, "Không có size mã " + skuCode + ".", Map.of("sku", skuCode));
    }

    /** Unknown, not yet on sale or no longer on sale: one answer, so unreleased codes cannot be probed. */
    public static InventoryException variantNotFound(String variantCode) {
        return new InventoryException(
                InventoryErrorCode.VARIANT_NOT_FOUND,
                "Không có phối màu mã " + variantCode + ".",
                Map.of("variant", variantCode));
    }

    /** INV-04: the change would leave less on hand than is held for unfinished orders, or less than zero. */
    public static InventoryException belowReserved(String skuCode, int change) {
        return new InventoryException(
                InventoryErrorCode.STOCK_BELOW_RESERVED,
                "Không thể giảm tồn của " + skuCode + " xuống dưới số đang giữ cho đơn hàng.",
                Map.of("sku", skuCode, "change", change));
    }
}
