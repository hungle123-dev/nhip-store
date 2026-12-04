package com.fashionshop.shared.domain;

import java.util.Map;

/**
 * The caller based its change on version {@code expected}, but the data is now at {@code actual}.
 * Never retried automatically: a person must look at the new data first (lesson G4.07, 5.4).
 */
public class StaleVersionException extends DomainException {

    private static final long serialVersionUID = 1L;

    public StaleVersionException(String what, long expected, long actual) {
        super(
                SharedError.STALE_VERSION,
                "Dữ liệu đã được người khác thay đổi. Hãy tải lại rồi sửa tiếp.",
                Map.of("resource", what, "expectedVersion", expected, "currentVersion", actual));
    }
}
