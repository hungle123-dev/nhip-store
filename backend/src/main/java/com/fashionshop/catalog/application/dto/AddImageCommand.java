package com.fashionshop.catalog.application.dto;

import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** IMG-01: a photo for colourway {@code code}; a blank {@code alt} gets the default of IMG-05. */
public record AddImageCommand(
        UUID productId,
        long expectedVersion,
        String code,
        @Nullable String alt,
        ImageFileInput file) {}
