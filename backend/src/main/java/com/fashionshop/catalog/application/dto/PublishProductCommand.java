package com.fashionshop.catalog.application.dto;

import java.util.UUID;

/** CAT-19: put product {@code productId} on sale, as of the version the admin saw. */
public record PublishProductCommand(UUID productId, long expectedVersion) {}
