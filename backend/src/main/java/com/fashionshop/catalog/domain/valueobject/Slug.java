package com.fashionshop.catalog.domain.valueobject;

import java.util.regex.Pattern;

/**
 * The URL name of a product: {@code ultraboost-light}. Lower case letters, digits and single hyphens.
 * The web layer already rejects a bad format with 400; this check only stops a bug from storing one.
 */
public record Slug(String value) {

    public static final String PATTERN = "^[a-z0-9]+(-[a-z0-9]+)*$";
    public static final int MAX_LENGTH = 120;
    private static final Pattern FORMAT = Pattern.compile(PATTERN);

    public Slug {
        if (value.length() > MAX_LENGTH || !FORMAT.matcher(value).matches()) {
            throw new IllegalArgumentException("Not a slug: " + value);
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
