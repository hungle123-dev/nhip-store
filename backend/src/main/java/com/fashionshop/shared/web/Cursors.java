package com.fashionshop.shared.web;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Opaque cursors for keyset paging (lesson G4.01 8.3): the client sends back what it got and never builds one.
 * A cursor is the position of the last row shown, its values joined and then Base64url-encoded, so the server
 * may change what goes in without breaking clients.
 */
public final class Cursors {

    public static final String PARAMETER = "cursor";

    private static final String SEPARATOR = "|";

    private Cursors() {}

    /** Values must not contain {@code |}: times, IDs and numbers do not. */
    public static String encode(String... values) {
        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(String.join(SEPARATOR, values).getBytes(StandardCharsets.UTF_8));
    }

    /** The values of a cursor with {@code parts} values, or 400 {@code VALIDATION_FAILED} for anything else. */
    public static List<String> decode(String cursor, int parts) {
        try {
            var text = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
            var values = List.of(text.split(Pattern.quote(SEPARATOR), -1));
            if (values.size() == parts) {
                return values;
            }
        } catch (IllegalArgumentException notBase64) {
            // answered below, like a wrong number of parts
        }
        throw InvalidParameterException.cursor();
    }
}
