package com.fashionshop.shared.config;

import io.swagger.v3.core.converter.AnnotatedType;
import io.swagger.v3.core.converter.ModelConverter;
import io.swagger.v3.core.converter.ModelConverterContext;
import io.swagger.v3.core.util.Json;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.servers.Server;
import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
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
     * Code is {@code @NullMarked}: a record component is always present unless it is {@code @Nullable}, and
     * absent values are omitted from JSON (non_null). Publishing exactly that as {@code required} gives the
     * frontend generated types that match the wire: {@code salePrice?: MoneyResponse}, {@code name: string}.
     * springdoc cannot see JSpecify's {@code @Nullable} (a type-use annotation), so read the records directly.
     */
    @Bean
    ModelConverter requiredUnlessNullable() {
        return new ModelConverter() {
            @Override
            public @Nullable Schema<?> resolve(
                    AnnotatedType type, ModelConverterContext context, Iterator<ModelConverter> chain) {
                if (!chain.hasNext()) {
                    return null;
                }
                Schema<?> resolved = chain.next().resolve(type, context, chain);
                Class<?> raw = Json.mapper().constructType(type.getType()).getRawClass();
                if (resolved != null && raw.isRecord()) {
                    markRequired(definitionOf(resolved, context), raw);
                }
                return resolved;
            }
        };
    }

    private static @Nullable Schema<?> definitionOf(Schema<?> resolved, ModelConverterContext context) {
        var ref = resolved.get$ref();
        return ref == null ? resolved : context.getDefinedModels().get(ref.substring(ref.lastIndexOf('/') + 1));
    }

    @SuppressWarnings("rawtypes")
    private static void markRequired(@Nullable Schema<?> schema, Class<?> record) {
        if (schema == null || schema.getProperties() == null) {
            return;
        }
        Map<String, Schema> properties = schema.getProperties();
        List<String> required = Arrays.stream(record.getRecordComponents())
                .filter(component -> !component.getAnnotatedType().isAnnotationPresent(Nullable.class))
                .map(RecordComponent::getName)
                .filter(properties::containsKey)
                .sorted()
                .toList();
        schema.setRequired(required.isEmpty() ? null : required);
    }
}
