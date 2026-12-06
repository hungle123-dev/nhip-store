package com.fashionshop.shared.web;

/** The {@code Idempotency-Key} header is missing or is not a UUID; answered with 400 (INV-07). */
public class BadIdempotencyKeyException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final boolean missing;

    private BadIdempotencyKeyException(boolean missing, String message) {
        super(message);
        this.missing = missing;
    }

    static BadIdempotencyKeyException missing() {
        return new BadIdempotencyKeyException(
                true,
                "Thiếu header Idempotency-Key. Hãy tạo một UUID cho mỗi thao tác và gửi lại đúng UUID đó khi thử lại.");
    }

    static BadIdempotencyKeyException malformed() {
        return new BadIdempotencyKeyException(false, "phải là một UUID");
    }

    /** False when the header is there but malformed: that is an ordinary 400 {@code VALIDATION_FAILED}. */
    boolean isMissing() {
        return missing;
    }
}
