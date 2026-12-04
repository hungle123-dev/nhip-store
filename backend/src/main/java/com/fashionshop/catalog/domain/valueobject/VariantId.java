package com.fashionshop.catalog.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

public record VariantId(UUID value) {

    public VariantId {
        Objects.requireNonNull(value, "value");
    }
}
