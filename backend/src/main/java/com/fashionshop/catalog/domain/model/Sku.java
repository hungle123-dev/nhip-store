package com.fashionshop.catalog.domain.model;

import com.fashionshop.catalog.domain.valueobject.SizeLabel;
import com.fashionshop.catalog.domain.valueobject.SkuSpec;
import com.fashionshop.shared.domain.SkuId;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

/**
 * One size of one colourway: the unit that has stock (inventory keys on {@link SkuId}). Part of the
 * {@link Product} aggregate and created only through it, so its constructor is package-private.
 */
public final class Sku {

    private final SkuId id;
    private final String code;
    private final SkuSpec spec;
    private final Instant createdAt;
    private final Instant updatedAt;

    private Sku(SkuId id, String code, SkuSpec spec, Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.code = code;
        this.spec = spec;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    static Sku create(SkuId id, String code, SkuSpec spec, Instant now) {
        return new Sku(id, code, spec, now, now);
    }

    /** Rebuilds a stored size. For repository adapters only; new sizes go through {@link Product#addSku}. */
    @SuppressWarnings("checkstyle:ParameterNumber")
    public static Sku restore(SkuId id, String code, SkuSpec spec, Instant createdAt, Instant updatedAt) {
        return new Sku(id, code, spec, createdAt, updatedAt);
    }

    public SkuId id() {
        return id;
    }

    public String code() {
        return code;
    }

    public SizeLabel size() {
        return spec.size();
    }

    public int sizeOrder() {
        return spec.sizeOrder();
    }

    public @Nullable String gtin() {
        return spec.gtin();
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }
}
