package com.fashionshop.shared.domain;

/**
 * A stable, machine-readable error identifier returned to clients in Problem Details as {@code code}.
 *
 * <p>Each business module declares its own enum implementing this interface, for example
 * {@code CatalogErrorCode.SLUG_TAKEN}. Clients branch on {@link #code()}, never on message text
 * (docs/engineering/coding-conventions.md 3.4).
 *
 * <p>The domain states what <em>kind</em> of failure it is ({@link ErrorCategory}); only the web layer
 * knows which HTTP status that becomes (lesson G4.01, 12.1 decision 5).
 */
public interface ErrorCode {

    /** Upper snake case identifier, e.g. {@code OUT_OF_STOCK}. */
    String code();

    ErrorCategory category();
}
