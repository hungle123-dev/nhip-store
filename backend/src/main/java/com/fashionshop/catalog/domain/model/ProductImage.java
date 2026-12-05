package com.fashionshop.catalog.domain.model;

import com.fashionshop.catalog.domain.valueobject.ImageId;
import com.fashionshop.catalog.domain.valueobject.ImageType;
import com.fashionshop.catalog.domain.valueobject.NewImage;
import java.time.Instant;

/**
 * One photo of a colourway (BR-63). Its place in {@link Variant#images()} is its role ({@link ImageRole#at}):
 * the first is the main image, the second the hover image (IMG-07). No flag is stored for that, so the two can
 * never disagree (lesson G0.17 5).
 */
public final class ProductImage {

    /** IMG-05: long enough for "product name – colour name", short enough for a screen reader. */
    public static final int MAX_ALT_LENGTH = 150;

    private final ImageId id;
    private final ImageType type;
    private final String storageKey;
    private final String alt;
    private final Instant createdAt;

    @SuppressWarnings("checkstyle:ParameterNumber")
    private ProductImage(ImageId id, ImageType type, String storageKey, String alt, Instant createdAt) {
        if (alt.isBlank() || alt.length() > MAX_ALT_LENGTH) {
            throw new IllegalArgumentException("alt must be 1-" + MAX_ALT_LENGTH + " characters");
        }
        this.id = id;
        this.type = type;
        this.storageKey = storageKey;
        this.alt = alt;
        this.createdAt = createdAt;
    }

    static ProductImage create(NewImage image, String alt, Instant now) {
        return new ProductImage(image.id(), image.type(), image.storageKey(), alt, now);
    }

    /** Rebuilds a stored image. For repository adapters only. */
    @SuppressWarnings("checkstyle:ParameterNumber")
    public static ProductImage restore(ImageId id, ImageType type, String storageKey, String alt, Instant createdAt) {
        return new ProductImage(id, type, storageKey, alt, createdAt);
    }

    public ImageId id() {
        return id;
    }

    public ImageType type() {
        return type;
    }

    public String storageKey() {
        return storageKey;
    }

    public String alt() {
        return alt;
    }

    public Instant createdAt() {
        return createdAt;
    }
}
