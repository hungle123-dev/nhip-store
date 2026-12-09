package com.fashionshop.shared.application;

import java.util.List;

/**
 * Which page of a list a use case is asked for. Pages are numbered from 1; the web layer clamps what the
 * client sent ({@code shared.web.PageQuery}), so a value out of range here is a bug, not bad input.
 */
public record PageRequest(int number, int size) {

    public PageRequest {
        if (number < 1 || size < 1) {
            throw new IllegalArgumentException("Bad page request: number=" + number + ", size=" + size);
        }
    }

    /** Rows to skip before this page, as a {@code long} so a large page number cannot overflow. */
    public long offset() {
        return (long) (number - 1) * size;
    }

    /** This page of the list, holding {@code items} out of {@code totalItems}. */
    public <T> Page<T> page(List<T> items, long totalItems) {
        return new Page<>(items, number, size, totalItems);
    }
}
