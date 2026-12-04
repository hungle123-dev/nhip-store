package com.fashionshop.shared.domain;

/**
 * A stable, machine-readable error identifier returned to clients in Problem Details as {@code code}.
 *
 * <p>Each business module declares its own enum implementing this interface, for example
 * {@code OrderingError.ORDER_NOT_CANCELLABLE}. Clients branch on {@link #code()}, never on message text
 * (docs/engineering/coding-conventions.md 3.4).
 */
public interface ErrorCode {

    /** Upper snake case identifier, e.g. {@code OUT_OF_STOCK}. */
    String code();

    /** HTTP status the error maps to, e.g. 409 for a business conflict, 422 for a rule violation. */
    int httpStatus();
}
