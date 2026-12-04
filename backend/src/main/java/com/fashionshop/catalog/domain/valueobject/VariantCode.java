package com.fashionshop.catalog.domain.valueobject;

import java.util.regex.Pattern;

/**
 * The public code of a colourway, {@code RN1024-WHT}: part of the product URL {@code /p/{slug}/{code}}
 * and the prefix of every SKU code. Never changes once created, so links and order history stay valid.
 */
public record VariantCode(String value) {

    public static final String PATTERN = "^[A-Z0-9]+(-[A-Z0-9]+)*$";
    public static final int MAX_LENGTH = 32;
    private static final Pattern FORMAT = Pattern.compile(PATTERN);

    public VariantCode {
        if (value.length() > MAX_LENGTH || !FORMAT.matcher(value).matches()) {
            throw new IllegalArgumentException("Not a variant code: " + value);
        }
    }

    /** SKU code = variant code + size, {@code RN1024-WHT-42}. Unique because sizes contain no hyphen. */
    public String skuCode(SizeLabel size) {
        return value + "-" + size.value();
    }

    @Override
    public String toString() {
        return value;
    }
}
