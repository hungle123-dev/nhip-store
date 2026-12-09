package com.fashionshop.shared.web;

import com.fashionshop.shared.application.PageRequest;

/**
 * Validated {@code page} and {@code size} query parameters. Out-of-range values are clamped instead of
 * rejected, so a hand-edited URL still shows something sensible.
 */
public record PageQuery(int page, int size) {

    public static final int DEFAULT_SIZE = 24;
    public static final int MAX_SIZE = 48;

    public PageQuery {
        page = Math.max(page, 1);
        size = size < 1 ? DEFAULT_SIZE : Math.min(size, MAX_SIZE);
    }

    public static PageQuery of(Integer page, Integer size) {
        return new PageQuery(page == null ? 1 : page, size == null ? DEFAULT_SIZE : size);
    }

    /** The clamped values as the application takes them. */
    public PageRequest toRequest() {
        return new PageRequest(page, size);
    }
}
