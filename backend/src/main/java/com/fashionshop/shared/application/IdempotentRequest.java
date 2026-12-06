package com.fashionshop.shared.application;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * A request that may be retried with the same {@code key} (INV-07, lesson G4.12 6).
 *
 * @param scope whose key it is, the signed-in user: two people who pick the same key are two requests
 * @param fingerprint SHA-256 of the operation and its input, so the same key sent with another request is caught
 */
public record IdempotentRequest(String scope, UUID key, String fingerprint) {

    private static final char SEPARATOR = '\u001f';
    private static final char NULL = '\u0000';

    /**
     * {@code operation} names what is being done ({@code inventory.record-movement}), so one key reused for two
     * different actions is caught too. {@code input} is every value that changes the outcome, in a fixed order.
     */
    public static IdempotentRequest of(String scope, UUID key, String operation, @Nullable Object... input) {
        var text = new StringBuilder(operation);
        for (var value : input) {
            text.append(SEPARATOR).append(value == null ? String.valueOf(NULL) : value.toString());
        }
        return new IdempotentRequest(scope, key, sha256(text.toString()));
    }

    private static String sha256(String text) {
        try {
            var digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException everyJdkHasIt) {
            throw new IllegalStateException(everyJdkHasIt);
        }
    }
}
