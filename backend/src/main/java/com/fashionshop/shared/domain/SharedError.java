package com.fashionshop.shared.domain;

/** Errors that are not owned by one business module. */
public enum SharedError implements ErrorCode {
    STALE_VERSION(ErrorCategory.STALE_VERSION),
    /** INV-07: the same idempotency key came back with a different request. */
    IDEMPOTENCY_KEY_REUSED(ErrorCategory.RULE_VIOLATION);

    private final ErrorCategory category;

    SharedError(ErrorCategory category) {
        this.category = category;
    }

    @Override
    public String code() {
        return name();
    }

    @Override
    public ErrorCategory category() {
        return category;
    }
}
