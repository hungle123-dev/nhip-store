package com.fashionshop.shared.config;

import java.time.Clock;
import java.time.Duration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The only place allowed to touch the system clock (docs/engineering/coding-conventions.md 2.3).
 * Business code receives {@link Clock} by injection so TTLs and expirations are testable.
 *
 * <p>The clock ticks in microseconds, the precision of PostgreSQL's {@code TIMESTAMPTZ}. With a finer clock a
 * response would show a time the database cannot store, and reading the same row back would give another one
 * (seen with {@code firstPublishedAt}: {@code .890244200Z} answered, {@code .890244Z} stored).
 */
@Configuration(proxyBeanMethods = false)
class TimeConfig {

    static final Duration TICK = Duration.ofNanos(1_000);

    @Bean
    Clock clock() {
        return Clock.tick(Clock.systemUTC(), TICK);
    }
}
