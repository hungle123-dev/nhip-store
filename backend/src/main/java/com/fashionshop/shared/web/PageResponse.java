package com.fashionshop.shared.web;

import com.fashionshop.shared.application.Page;
import java.util.List;
import java.util.function.Function;

/** Page-numbered list response: {@code {"items": [...], "page": {...}}}. Pages are numbered from 1. */
public record PageResponse<T>(List<T> items, PageMetadata page) {

    public PageResponse {
        items = List.copyOf(items);
    }

    /** The JSON shape of a page a use case returned. */
    public static <T> PageResponse<T> from(Page<T> page) {
        long totalPages = page.totalItems() == 0 ? 0 : (page.totalItems() + page.size() - 1) / page.size();
        return new PageResponse<>(
                page.items(), new PageMetadata(page.number(), page.size(), page.totalItems(), totalPages));
    }

    public <R> PageResponse<R> map(Function<? super T, R> mapper) {
        return new PageResponse<>(items.stream().<R>map(mapper).toList(), page);
    }

    public record PageMetadata(int number, int size, long totalItems, long totalPages) {}
}
