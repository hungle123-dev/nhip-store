package com.fashionshop.catalog.infrastructure.web;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/**
 * IMG-06: every image ID of the colourway, first to last. Whether the list names each image exactly once is a
 * product rule (422), not a format check: only the product knows its images. The size cap only keeps an
 * absurd body out; 20 is the highest image cap the configuration accepts.
 */
record ReorderImagesRequest(@NotNull @Size(max = 20) List<@NotNull UUID> imageIds) {}
