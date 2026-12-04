package com.fashionshop.catalog.domain.valueobject;

import java.util.regex.Pattern;

/** A size as printed on the label: {@code 42}, {@code 42.5}, {@code M}, {@code 2XL}. */
public record SizeLabel(String value) {

    public static final String PATTERN = "^[0-9A-Z.]{1,8}$";
    private static final Pattern FORMAT = Pattern.compile(PATTERN);

    public SizeLabel {
        if (!FORMAT.matcher(value).matches()) {
            throw new IllegalArgumentException("Not a size label: " + value);
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
