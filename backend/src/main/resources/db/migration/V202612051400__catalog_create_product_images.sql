-- Photos of a colourway (BR-63, ADR-0012). The file lives in object storage; the row keeps its key.
-- The role of an image (main, hover) is its position, so no flag is stored (IMG-07).
CREATE TABLE catalog.product_images
(
    id          UUID        NOT NULL,
    variant_id  UUID        NOT NULL,
    position    INTEGER     NOT NULL, -- 0 is the main image, 1 the hover image
    media_type  TEXT        NOT NULL,
    storage_key TEXT        NOT NULL, -- products/<product id>/<image id>.<ext>
    alt         TEXT        NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_product_images PRIMARY KEY (id),
    CONSTRAINT fk_product_images_variant_id FOREIGN KEY (variant_id) REFERENCES catalog.product_variants (id),
    CONSTRAINT ux_product_images_storage_key UNIQUE (storage_key),
    -- Deferred to the end of the transaction: reordering (IMG-06) swaps positions one row at a time.
    -- Also serves loading a colourway's images by variant_id (leading column), so no extra index.
    CONSTRAINT ux_product_images_variant_position UNIQUE (variant_id, position) DEFERRABLE INITIALLY DEFERRED,
    CONSTRAINT ck_product_images_position CHECK (position >= 0),
    CONSTRAINT ck_product_images_media_type CHECK (media_type IN ('image/jpeg', 'image/png', 'image/webp')),
    CONSTRAINT ck_product_images_alt CHECK (char_length(alt) BETWEEN 1 AND 150)
);
