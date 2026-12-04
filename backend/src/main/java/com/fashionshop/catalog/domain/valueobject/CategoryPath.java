package com.fashionshop.catalog.domain.valueobject;

import java.util.regex.Pattern;

/** Where a category sits in the two-level tree: {@code giay} or {@code giay/chay-bo} (ADR-0008). */
public record CategoryPath(String value) {

    public static final String PATTERN = "^[a-z0-9]+(-[a-z0-9]+)*(/[a-z0-9]+(-[a-z0-9]+)*)?$";
    private static final Pattern FORMAT = Pattern.compile(PATTERN);

    public CategoryPath {
        if (!FORMAT.matcher(value).matches()) {
            throw new IllegalArgumentException("Not a category path: " + value);
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
