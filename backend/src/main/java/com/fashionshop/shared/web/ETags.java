package com.fashionshop.shared.web;

import org.jspecify.annotations.Nullable;

/**
 * Optimistic locking over HTTP (lesson G4.01 10, G4.07 5.6): the entity version travels as a strong
 * ETag {@code "7"}; edits send it back in {@code If-Match}. A missing header is 428, a stale one 412.
 */
public final class ETags {

    private ETags() {}

    public static String of(long version) {
        return "\"" + version + "\"";
    }

    /** The version named by {@code If-Match}; a value that is not one of our ETags can never match. */
    public static long requireVersion(@Nullable String ifMatch) {
        if (ifMatch == null || ifMatch.isBlank()) {
            throw new PreconditionRequiredException();
        }
        var value = ifMatch.strip();
        if (value.length() < 3 || !value.startsWith("\"") || !value.endsWith("\"")) {
            return -1;
        }
        try {
            return Long.parseLong(value.substring(1, value.length() - 1));
        } catch (NumberFormatException notOurs) {
            return -1;
        }
    }
}
