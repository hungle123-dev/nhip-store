package com.fashionshop.shared.web;

import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * The {@code Idempotency-Key} header (INV-07, lesson G4.12 6.2). The client makes one UUID per intent, when the
 * user presses the button, and sends that same UUID with every retry of it.
 */
public final class IdempotencyKeys {

    public static final String HEADER = "Idempotency-Key";

    private IdempotencyKeys() {}

    /** The key, or 400: {@code IDEMPOTENCY_KEY_REQUIRED} when absent, {@code VALIDATION_FAILED} when not a UUID. */
    public static UUID require(@Nullable String header) {
        if (header == null || header.isBlank()) {
            throw BadIdempotencyKeyException.missing();
        }
        try {
            return UUID.fromString(header.strip());
        } catch (IllegalArgumentException notAUuid) {
            throw BadIdempotencyKeyException.malformed();
        }
    }
}
