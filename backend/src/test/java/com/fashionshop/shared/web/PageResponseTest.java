package com.fashionshop.shared.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.fashionshop.shared.application.Page;
import com.fashionshop.shared.application.PageRequest;
import java.util.List;
import org.junit.jupiter.api.Test;

class PageResponseTest {

    @Test
    void clampsOutOfRangeQueries() {
        assertThat(PageQuery.of(0, 500)).isEqualTo(new PageQuery(1, PageQuery.MAX_SIZE));
        assertThat(PageQuery.of(null, null)).isEqualTo(new PageQuery(1, PageQuery.DEFAULT_SIZE));
        assertThat(PageQuery.of(3, 24).toRequest()).isEqualTo(new PageRequest(3, 24));
    }

    @Test
    void computesTotalPages() {
        var page = PageResponse.of(List.of("a", "b"), PageQuery.of(2, 2), 5);

        assertThat(page.page()).isEqualTo(new PageResponse.PageMetadata(2, 2, 5, 3));
        assertThat(PageResponse.of(List.of(), PageQuery.of(1, 24), 0).page().totalPages())
                .isZero();
    }

    @Test
    void mapsItemsKeepingMetadata() {
        var page = PageResponse.of(List.of(1, 2), PageQuery.of(1, 24), 2).map(i -> "#" + i);

        assertThat(page.items()).containsExactly("#1", "#2");
        assertThat(page.page().totalItems()).isEqualTo(2);
    }

    @Test
    void wrapsAPageAUseCaseReturned() {
        var page = PageResponse.from(new Page<>(List.of("a"), 3, 2, 5));

        assertThat(page.items()).containsExactly("a");
        assertThat(page.page()).isEqualTo(new PageResponse.PageMetadata(3, 2, 5, 3));
    }
}
