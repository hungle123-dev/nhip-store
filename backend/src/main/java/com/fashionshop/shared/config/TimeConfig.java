package com.fashionshop.shared.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The only place allowed to touch the system clock (docs/engineering/coding-conventions.md 2.3).
 * Business code receives {@link Clock} by injection so TTLs and expirations are testable.
 */
@Configuration(proxyBeanMethods = false)
class TimeConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
