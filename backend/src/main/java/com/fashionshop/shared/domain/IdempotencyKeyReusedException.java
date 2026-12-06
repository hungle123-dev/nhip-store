package com.fashionshop.shared.domain;

/**
 * The caller sent a key it had already used for another request (INV-07). The server does not guess which one
 * was meant: it is a bug on the caller's side (lesson G4.12 6.2), so 422 and nothing is done.
 */
public class IdempotencyKeyReusedException extends DomainException {

    private static final long serialVersionUID = 1L;

    public IdempotencyKeyReusedException() {
        super(
                SharedError.IDEMPOTENCY_KEY_REUSED,
                "Idempotency-Key này đã được dùng cho một yêu cầu khác. Hãy tạo key mới cho mỗi thao tác.");
    }
}
