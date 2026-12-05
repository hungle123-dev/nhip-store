package com.fashionshop.catalog.domain.valueobject;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * An image about to join a colourway.
 *
 * @param storageKey where the file is (or is about to be) stored; the domain keeps it, it does not read it
 * @param alt what a screen reader says (IMG-05); blank means "let the product choose"
 */
public record NewImage(
        ImageId id,
        ImageType type,
        String storageKey,
        @Nullable String alt) {

    public NewImage {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(storageKey, "storageKey");
        alt = alt == null || alt.isBlank() ? null : alt.strip();
    }
}
