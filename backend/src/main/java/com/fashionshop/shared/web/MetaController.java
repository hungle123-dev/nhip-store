package com.fashionshop.shared.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Clock;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Tiny public endpoint proving the whole chain FE → proxy → BE works (milestone M0). */
@RestController
@RequestMapping("/api/v1/meta")
@Tag(name = "Meta")
class MetaController {

    private final Clock clock;
    private final String applicationName;

    MetaController(Clock clock, @Value("${spring.application.name}") String applicationName) {
        this.clock = clock;
        this.applicationName = applicationName;
    }

    @GetMapping
    @Operation(summary = "Thông tin cơ bản của API, dùng để kiểm tra kết nối")
    MetaResponse meta() {
        return new MetaResponse(applicationName, "v1", Instant.now(clock));
    }

    record MetaResponse(String name, String apiVersion, Instant serverTime) {}
}
