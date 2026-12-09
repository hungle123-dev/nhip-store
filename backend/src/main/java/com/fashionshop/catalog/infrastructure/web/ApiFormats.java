package com.fashionshop.catalog.infrastructure.web;

/**
 * Formats checked at the API boundary (400 when wrong, coding-conventions 2.7). They repeat the domain value
 * objects' formats on purpose, because this layer does not see the domain; ApiFormatsTest keeps them equal.
 */
final class ApiFormats {

    static final String SLUG = "^[a-z0-9]+(-[a-z0-9]+)*$";
    static final int SLUG_MAX = 120;
    static final String CATEGORY_PATH = "^[a-z0-9]+(-[a-z0-9]+)*(/[a-z0-9]+(-[a-z0-9]+)*)?$";
    static final String VARIANT_CODE = "^[A-Z0-9]+(-[A-Z0-9]+)*$";
    static final int VARIANT_CODE_MAX = 32;
    static final String SIZE = "^[0-9A-Z.]{1,8}$";
    static final String GTIN = "^[0-9]{8,14}$";
    static final int ALT_MAX = 150;

    private ApiFormats() {}
}
