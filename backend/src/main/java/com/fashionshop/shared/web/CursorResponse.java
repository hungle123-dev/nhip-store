package com.fashionshop.shared.web;

import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Cursor-paged list response: {@code {"items": [...], "nextCursor": "..."}}. No {@code nextCursor} means the
 * last page (docs/engineering/coding-conventions.md 3).
 */
public record CursorResponse<T>(List<T> items, @Nullable String nextCursor) {

    public CursorResponse {
        items = List.copyOf(items);
    }
}
