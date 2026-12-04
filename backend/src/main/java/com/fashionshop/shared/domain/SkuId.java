package com.fashionshop.shared.domain;

import java.util.Objects;
import java.util.UUID;

/**
 * Identity of one size of one colourway. Lives in the shared kernel because catalog, inventory, cart and
 * ordering all refer to it, and only by this ID (ADR-0001, repo-structure.md 2.1).
 */
public record SkuId(UUID value) {

    public SkuId {
        Objects.requireNonNull(value, "value");
    }
}
