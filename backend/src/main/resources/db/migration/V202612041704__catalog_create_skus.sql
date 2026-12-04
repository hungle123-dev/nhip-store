-- One size of a colourway: the unit that has stock (inventory refers to skus.id without a FK, ADR-0001).
CREATE TABLE catalog.skus
(
    id         UUID        NOT NULL,
    variant_id UUID        NOT NULL,
    code       TEXT        NOT NULL, -- <variant code>-<size>, e.g. RN1024-WHT-42
    size_label TEXT        NOT NULL,
    size_order INTEGER     NOT NULL, -- sorts S < M < L and 39 < 40 < 41 alike
    gtin       TEXT,                 -- NULL until the barcode is known
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_skus PRIMARY KEY (id),
    CONSTRAINT fk_skus_variant_id FOREIGN KEY (variant_id) REFERENCES catalog.product_variants (id),
    CONSTRAINT ux_skus_code UNIQUE (code),
    -- Also serves loading a variant's sizes by variant_id (leading column), so no extra index.
    CONSTRAINT ux_skus_variant_size UNIQUE (variant_id, size_label),
    CONSTRAINT ux_skus_gtin UNIQUE (gtin), -- NULLs never collide
    -- No '/' or '-' in a size: it appears in URLs and is the last segment of the SKU code.
    CONSTRAINT ck_skus_size_label CHECK (size_label ~ '^[0-9A-Z.]{1,8}$'),
    CONSTRAINT ck_skus_gtin CHECK (gtin ~ '^[0-9]{8,14}$')
);
