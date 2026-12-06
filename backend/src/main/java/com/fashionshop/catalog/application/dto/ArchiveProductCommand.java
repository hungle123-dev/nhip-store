package com.fashionshop.catalog.application.dto;

import java.util.UUID;

/** CAT-21: take product {@code productId} off sale, as of the version the admin saw. */
public record ArchiveProductCommand(UUID productId, long expectedVersion) {}
