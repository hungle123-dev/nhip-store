package com.fashionshop.catalog.domain.valueobject;

import com.fashionshop.catalog.domain.exception.CatalogErrorCode;
import com.fashionshop.catalog.domain.exception.CatalogRuleViolationException;
import com.fashionshop.shared.domain.Money;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/**
 * The price of a colourway (BR-02): a list price and an optional sale price, which may be limited to a
 * window {@code [saleStartsAt, saleEndsAt)}. A window end without a start means "sale until"; neither
 * means the sale has no time limit. Immutable: a price change replaces the whole value.
 */
public record VariantPrice(
        Money listPrice,
        @Nullable Money salePrice,
        @Nullable Instant saleStartsAt,
        @Nullable Instant saleEndsAt) {

    public VariantPrice {
        if (listPrice.isZero()) {
            throw violation(CatalogErrorCode.INVALID_PRICE, "Giá niêm yết phải lớn hơn 0.", listPrice, salePrice);
        }
        if (salePrice != null && (salePrice.isZero() || !salePrice.isLessThan(listPrice))) {
            throw violation(
                    CatalogErrorCode.INVALID_PRICE,
                    "Giá sale phải lớn hơn 0 và nhỏ hơn giá niêm yết.",
                    listPrice,
                    salePrice);
        }
        checkWindow(salePrice, saleStartsAt, saleEndsAt);
    }

    public static VariantPrice listOnly(Money listPrice) {
        return new VariantPrice(listPrice, null, null, null);
    }

    /** BR-02: the sale price while the sale is running, otherwise the list price. */
    public Money currentPrice(Instant now) {
        return salePrice != null && isSaleRunning(now) ? salePrice : listPrice;
    }

    public boolean isOnSale(Instant now) {
        return salePrice != null && isSaleRunning(now);
    }

    /** BR-02: the percentage shown on the badge, rounded down so we never promise more than we give. */
    public int discountPercent(Instant now) {
        if (!isOnSale(now) || salePrice == null) {
            return 0;
        }
        return (int) ((listPrice.amount() - salePrice.amount()) * 100 / listPrice.amount());
    }

    private boolean isSaleRunning(Instant now) {
        return (saleStartsAt == null || !now.isBefore(saleStartsAt))
                && (saleEndsAt == null || now.isBefore(saleEndsAt));
    }

    private static void checkWindow(@Nullable Money salePrice, @Nullable Instant startsAt, @Nullable Instant endsAt) {
        if (salePrice == null && (startsAt != null || endsAt != null)) {
            throw new CatalogRuleViolationException(
                    CatalogErrorCode.INVALID_SALE_WINDOW, "Chỉ đặt khung giờ sale khi có giá sale.", Map.of());
        }
        if (startsAt != null && endsAt != null && !startsAt.isBefore(endsAt)) {
            throw new CatalogRuleViolationException(
                    CatalogErrorCode.INVALID_SALE_WINDOW,
                    "Giờ kết thúc sale phải sau giờ bắt đầu.",
                    Map.of("saleStartsAt", startsAt.toString(), "saleEndsAt", endsAt.toString()));
        }
    }

    private static CatalogRuleViolationException violation(
            CatalogErrorCode error, String message, Money listPrice, @Nullable Money salePrice) {
        Map<String, Object> arguments = new HashMap<>();
        arguments.put("listPrice", listPrice.amount());
        if (salePrice != null) {
            arguments.put("salePrice", salePrice.amount());
        }
        return new CatalogRuleViolationException(error, message, arguments);
    }
}
