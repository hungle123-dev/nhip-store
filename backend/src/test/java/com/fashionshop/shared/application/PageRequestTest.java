package com.fashionshop.shared.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class PageRequestTest {

    @Test
    void clampsOutOfRangeValues() {
        assertThat(PageRequest.of(0, 500)).isEqualTo(new PageRequest(1, PageRequest.MAX_SIZE));
        assertThat(PageRequest.of(-3, 0)).isEqualTo(new PageRequest(1, PageRequest.DEFAULT_SIZE));
        assertThat(PageRequest.of(null, null)).isEqualTo(new PageRequest(1, PageRequest.DEFAULT_SIZE));
    }

    @Test
    void offsetSkipsThePagesBefore() {
        assertThat(PageRequest.of(1, 24).offset()).isZero();
        assertThat(PageRequest.of(3, 24).offset()).isEqualTo(48);
    }

    @Test
    void offsetDoesNotOverflowOnLargePages() {
        assertThat(PageRequest.of(Integer.MAX_VALUE, 48).offset()).isEqualTo((Integer.MAX_VALUE - 1L) * 48);
    }

    @Test
    void wrapsRowsIntoThePage() {
        assertThat(PageRequest.of(2, 10).page(List.of("a"), 11)).isEqualTo(new Page<>(List.of("a"), 2, 10, 11));
    }
}
