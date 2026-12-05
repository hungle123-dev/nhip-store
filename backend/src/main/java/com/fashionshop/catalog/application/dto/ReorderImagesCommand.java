package com.fashionshop.catalog.application.dto;

import java.util.List;
import java.util.UUID;

/** IMG-06: every image of colourway {@code code}, in the order the admin wants them shown. */
public record ReorderImagesCommand(UUID productId, long expectedVersion, String code, List<UUID> imageIds) {

    public ReorderImagesCommand {
        imageIds = List.copyOf(imageIds);
    }
}
