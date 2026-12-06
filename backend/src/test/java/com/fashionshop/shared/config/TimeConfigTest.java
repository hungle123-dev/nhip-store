package com.fashionshop.shared.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.RepeatedTest;

/** Times the application hands out must survive a round trip through {@code TIMESTAMPTZ} unchanged. */
class TimeConfigTest {

    @RepeatedTest(20)
    void theClockNeverGoesBelowMicroseconds() {
        var now = new TimeConfig().clock().instant();

        assertThat(now.getNano() % 1_000).isZero();
    }
}
