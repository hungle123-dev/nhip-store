package com.fashionshop.shared.domain;

import java.util.Map;

/**
 * Base class for every business rule violation (docs/engineering/coding-conventions.md 2.6).
 *
 * <p>Subclasses name what went wrong ({@code OutOfStockException}) and carry an {@link ErrorCode}.
 * {@code arguments} are safe, non-personal values that help build the user-facing message.
 */
public abstract class DomainException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final transient ErrorCode errorCode;
    private final transient Map<String, Object> arguments;

    protected DomainException(ErrorCode errorCode, String message) {
        this(errorCode, message, Map.of());
    }

    protected DomainException(ErrorCode errorCode, String message, Map<String, Object> arguments) {
        super(message);
        this.errorCode = errorCode;
        this.arguments = Map.copyOf(arguments);
    }

    public ErrorCode errorCode() {
        return errorCode;
    }

    public Map<String, Object> arguments() {
        return arguments;
    }
}
