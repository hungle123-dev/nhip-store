package com.fashionshop.shared.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;
import org.junit.jupiter.api.Test;

class PageRequestTest {

    @Test
    void offsetSkipsThePagesBefore() {
        assertThat(new PageRequest(1, 24).offset()).isZero();
        assertThat(new PageRequest(3, 24).offset()).isEqualTo(48);
    }

    @Test
    void offsetDoesNotOverflowOnLargePages() {
        assertThat(new PageRequest(Integer.MAX_VALUE, 48).offset()).isEqualTo((Integer.MAX_VALUE - 1L) * 48);
    }

    @Test
    void refusesPagesTheWebLayerWouldHaveClamped() {
        assertThatIllegalArgumentException().isThrownBy(() -> new PageRequest(0, 24));
        assertThatIllegalArgumentException().isThrownBy(() -> new PageRequest(1, 0));
    }

    @Test
    void wrapsRowsIntoThePage() {
        assertThat(new PageRequest(2, 10).page(List.of("a"), 11)).isEqualTo(new Page<>(List.of("a"), 2, 10, 11));
    }
}
