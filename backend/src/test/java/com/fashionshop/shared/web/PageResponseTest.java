package com.fashionshop.shared.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.fashionshop.shared.application.Page;
import java.util.List;
import org.junit.jupiter.api.Test;

class PageResponseTest {

    @Test
    void computesTotalPages() {
        assertThat(PageResponse.from(new Page<>(List.of("a", "b"), 2, 2, 5)).page())
                .isEqualTo(new PageResponse.PageMetadata(2, 2, 5, 3));
        assertThat(PageResponse.from(new Page<>(List.of(), 1, 24, 0)).page().totalPages())
                .isZero();
    }

    @Test
    void mapsItemsKeepingMetadata() {
        var page = PageResponse.from(new Page<>(List.of(1, 2), 1, 24, 2)).map(i -> "#" + i);

        assertThat(page.items()).containsExactly("#1", "#2");
        assertThat(page.page().totalItems()).isEqualTo(2);
    }
}
