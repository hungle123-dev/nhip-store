package com.fashionshop.shared.web;

import com.fashionshop.shared.application.Page;
import java.util.List;
import java.util.function.Function;

/** Page-numbered list response: {@code {"items": [...], "page": {...}}}. Pages are numbered from 1. */
public record PageResponse<T>(List<T> items, PageMetadata page) {

    public PageResponse {
        items = List.copyOf(items);
    }

    public static <T> PageResponse<T> of(List<T> items, PageQuery query, long totalItems) {
        long totalPages = totalItems == 0 ? 0 : (totalItems + query.size() - 1) / query.size();
        return new PageResponse<>(items, new PageMetadata(query.page(), query.size(), totalItems, totalPages));
    }

    /** The JSON shape of a page a use case returned. */
    public static <T> PageResponse<T> from(Page<T> page) {
        return of(page.items(), new PageQuery(page.number(), page.size()), page.totalItems());
    }

    public <R> PageResponse<R> map(Function<? super T, R> mapper) {
        return new PageResponse<>(items.stream().<R>map(mapper).toList(), page);
    }

    public record PageMetadata(int number, int size, long totalItems, long totalPages) {}
}
