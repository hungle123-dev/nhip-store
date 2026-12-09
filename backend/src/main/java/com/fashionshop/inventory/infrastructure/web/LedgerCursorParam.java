package com.fashionshop.inventory.infrastructure.web;

import com.fashionshop.inventory.application.dto.LedgerCursor;
import com.fashionshop.shared.web.Cursors;
import com.fashionshop.shared.web.InvalidParameterException;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** The ledger's {@code cursor}: the time and ID of the last line shown, opaque to the client. */
final class LedgerCursorParam {

    private LedgerCursorParam() {}

    static @Nullable String encode(@Nullable LedgerCursor position) {
        return position == null
                ? null
                : Cursors.encode(position.at().toString(), position.id().toString());
    }

    static @Nullable LedgerCursor decode(@Nullable String cursor) {
        if (cursor == null || cursor.isBlank()) {
            return null;
        }
        var values = Cursors.decode(cursor.strip(), 2);
        try {
            return new LedgerCursor(Instant.parse(values.get(0)), UUID.fromString(values.get(1)));
        } catch (DateTimeParseException | IllegalArgumentException notOurs) {
            throw InvalidParameterException.cursor();
        }
    }
}
