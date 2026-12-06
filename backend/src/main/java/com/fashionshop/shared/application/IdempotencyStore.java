package com.fashionshop.shared.application;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Remembers what each idempotency key produced (INV-07, ADR-0014). Both methods run in the caller's
 * transaction: the key is kept only if the work it guards is kept, so a crash or a rejected request leaves no
 * half-claimed key behind, and a retry of a failed request simply runs again.
 */
public interface IdempotencyStore {

    /**
     * Claims the key. Empty: this is the first time, do the work and then {@link #complete}. Present: the
     * result an earlier request with the same key and the same input produced. While another transaction holds
     * the same key this waits for it to finish.
     *
     * @throws com.fashionshop.shared.domain.IdempotencyKeyReusedException the key was used for another request
     */
    <T> Optional<T> claim(IdempotentRequest request, Class<T> resultType);

    /** Stores the result the claimed key produced, for the retries to come. */
    void complete(IdempotentRequest request, Object result);

    /** Does {@code work} once per key: a retry gets the first result back and does nothing again. */
    default <T> T once(IdempotentRequest request, Class<T> resultType, Supplier<T> work) {
        return claim(request, resultType).orElseGet(() -> {
            var result = work.get();
            complete(request, result);
            return result;
        });
    }
}
