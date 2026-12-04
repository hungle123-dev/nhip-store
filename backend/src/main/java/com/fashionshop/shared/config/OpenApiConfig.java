package com.fashionshop.shared.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.servers.Server;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Fixed metadata for the code-first contract in contracts/openapi.json. The server is relative so the
 * generated file does not change with the port or host the spec was produced on.
 */
@Configuration(proxyBeanMethods = false)
class OpenApiConfig {

    @Bean
    OpenAPI openApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("NHỊP API")
                        .version("v1")
                        .description("Storefront and admin API. Errors follow RFC 9457 Problem Details."))
                .servers(List.of(new Server().url("/").description("Same origin as the storefront (ADR-0007)")));
    }

    /**
     * Code is {@code @NullMarked}: a DTO property is present unless declared nullable. Publishing that as
     * {@code required} gives the frontend non-optional generated types. A nullable property must say so with
     * {@code @Schema(types = {"string", "null"})} (or the matching type).
     */
    @Bean
    OpenApiCustomizer nonNullPropertiesAreRequired() {
        return openApi -> {
            if (openApi.getComponents() == null || openApi.getComponents().getSchemas() == null) {
                return;
            }
            openApi.getComponents().getSchemas().values().forEach(OpenApiConfig::markNonNullRequired);
        };
    }

    @SuppressWarnings("rawtypes")
    private static void markNonNullRequired(Schema<?> schema) {
        Map<String, Schema> properties = schema.getProperties();
        if (properties == null) {
            return;
        }
        var required = new ArrayList<String>();
        properties.forEach((name, property) -> {
            if (!isNullable(property)) {
                required.add(name);
            }
        });
        schema.setRequired(
                required.isEmpty() ? null : required.stream().sorted().toList());
    }

    private static boolean isNullable(Schema<?> property) {
        return Boolean.TRUE.equals(property.getNullable())
                || (property.getTypes() != null && property.getTypes().contains("null"));
    }
}
