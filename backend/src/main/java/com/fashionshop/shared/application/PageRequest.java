package com.fashionshop.shared.application;

import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Which page of a list is asked for. Pages are numbered from 1. Out-of-range values are clamped instead of
 * refused (GEN-07), so a hand-edited URL still shows something sensible and no caller can ask for more than
 * {@value #MAX_SIZE} rows at once.
 */
public record PageRequest(int number, int size) {

    public static final int DEFAULT_SIZE = 24;
    public static final int MAX_SIZE = 48;

    public PageRequest {
        number = Math.max(number, 1);
        size = size < 1 ? DEFAULT_SIZE : Math.min(size, MAX_SIZE);
    }

    /** From optional query parameters: page 1 and {@value #DEFAULT_SIZE} rows when left out. */
    public static PageRequest of(@Nullable Integer page, @Nullable Integer size) {
        return new PageRequest(page == null ? 1 : page, size == null ? DEFAULT_SIZE : size);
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
