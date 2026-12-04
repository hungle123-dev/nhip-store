package com.fashionshop.shared.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class UuidV7Test {

    @Test
    void hasVersion7AndRfcVariant() {
        var uuid = UuidV7.generate(Clock.systemUTC());

        assertThat(uuid.version()).isEqualTo(7);
        assertThat(uuid.variant()).isEqualTo(2);
    }

    @Test
    void embedsTheClockTimeSoIdsSortByCreation() {
        var earlier = Clock.fixed(Instant.parse("2026-12-04T00:00:00Z"), ZoneOffset.UTC);
        var later = Clock.fixed(Instant.parse("2026-12-04T00:00:00.001Z"), ZoneOffset.UTC);

        UUID first = UuidV7.generate(earlier);
        UUID second = UuidV7.generate(later);

        assertThat(first.getMostSignificantBits() >>> 16).isEqualTo(earlier.millis());
        assertThat(first.toString()).isLessThan(second.toString());
    }

    @Test
    void isUniqueWithinTheSameMillisecond() {
        var clock = Clock.fixed(Instant.parse("2026-12-04T00:00:00Z"), ZoneOffset.UTC);
        var seen = new HashSet<UUID>();

        for (int i = 0; i < 10_000; i++) {
            seen.add(UuidV7.generate(clock));
        }

        assertThat(seen).hasSize(10_000);
    }
}
