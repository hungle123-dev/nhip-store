package com.fashionshop.catalog.application.dto;

import java.util.UUID;

/** IMG-08: remove image {@code imageId} from colourway {@code code}. */
public record RemoveImageCommand(UUID productId, long expectedVersion, String code, UUID imageId) {}
