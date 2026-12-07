package com.fashionshop.inventory.infrastructure.web;

import com.fashionshop.inventory.application.dto.LedgerPosition;
import com.fashionshop.shared.web.Cursors;
import com.fashionshop.shared.web.InvalidParameterException;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** The ledger's {@code cursor}: the time and ID of the last line shown, opaque to the client. */
final class LedgerCursor {

    private LedgerCursor() {}

    static @Nullable String encode(@Nullable LedgerPosition position) {
        return position == null
                ? null
                : Cursors.encode(position.at().toString(), position.id().toString());
    }

    static @Nullable LedgerPosition decode(@Nullable String cursor) {
        if (cursor == null || cursor.isBlank()) {
            return null;
        }
        var values = Cursors.decode(cursor.strip(), 2);
        try {
            return new LedgerPosition(Instant.parse(values.get(0)), UUID.fromString(values.get(1)));
        } catch (DateTimeParseException | IllegalArgumentException notOurs) {
            throw InvalidParameterException.cursor();
        }
    }
}
