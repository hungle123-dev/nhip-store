package com.fashionshop.catalog.application.dto;

import com.fashionshop.shared.application.PageRequest;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * CAT-24, CAT-28, CAT-29: which page of the back-office product list, narrowed by status and by text.
 *
 * @param page which page; {@code PageRequest} clamps it (GEN-07)
 * @param statuses status names to keep; empty means every status
 * @param text matched against name and slug, ignoring case and accents; blank means no search
 */
public record ProductListQuery(
        PageRequest page, Set<String> statuses, @Nullable String text) {

    public ProductListQuery {
        statuses = Set.copyOf(statuses);
        text = text == null || text.isBlank() ? null : text.strip();
    }
}
