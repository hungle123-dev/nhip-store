package com.fashionshop.shared.application;

import java.util.List;
import java.util.function.Function;

/**
 * One page of a list, as a use case returns it. Pages are numbered from 1. The web layer turns it into its
 * JSON shape ({@code shared.web.PageResponse}); the application never sees HTTP types.
 */
public record Page<T>(List<T> items, int number, int size, long totalItems) {

    public Page {
        items = List.copyOf(items);
        if (number < 1 || size < 1 || totalItems < 0) {
            throw new IllegalArgumentException(
                    "Bad page: number=" + number + ", size=" + size + ", totalItems=" + totalItems);
        }
    }

    public <R> Page<R> map(Function<? super T, R> mapper) {
        return new Page<>(items.stream().<R>map(mapper).toList(), number, size, totalItems);
    }
}
