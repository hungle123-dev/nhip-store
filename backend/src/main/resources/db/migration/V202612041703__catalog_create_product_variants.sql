-- Colourway of a product: own code (URL /p/{slug}/{code}), price and images (ADR-0003).
-- Prices are whole đồng (BR-01); the sale rules of BR-02 are enforced here as the last line of defence.
CREATE TABLE catalog.product_variants
(
    id             UUID        NOT NULL,
    product_id     UUID        NOT NULL,
    code           TEXT        NOT NULL,
    color_name     TEXT        NOT NULL,
    color_family   TEXT        NOT NULL,
    list_price     BIGINT      NOT NULL,
    sale_price     BIGINT,
    sale_starts_at TIMESTAMPTZ,
    sale_ends_at   TIMESTAMPTZ,
    sort_order     INTEGER     NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL,
    updated_at     TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_product_variants PRIMARY KEY (id),
    CONSTRAINT fk_product_variants_product_id FOREIGN KEY (product_id) REFERENCES catalog.products (id),
    CONSTRAINT ux_product_variants_code UNIQUE (code),
    -- Also serves loading a product's variants by product_id (leading column), so no extra index.
    CONSTRAINT ux_product_variants_product_color UNIQUE (product_id, color_name),
    CONSTRAINT ck_product_variants_code CHECK (code ~ '^[A-Z0-9]+(-[A-Z0-9]+)*$'),
    CONSTRAINT ck_product_variants_color_family CHECK (color_family IN
        ('BLACK', 'WHITE', 'GREY', 'RED', 'BLUE', 'GREEN', 'YELLOW', 'ORANGE', 'PINK', 'PURPLE', 'BROWN', 'BEIGE', 'MULTI')),
    CONSTRAINT ck_product_variants_list_price CHECK (list_price > 0),
    CONSTRAINT ck_product_variants_sale_below_list CHECK (sale_price IS NULL OR (sale_price > 0 AND sale_price < list_price)),
    CONSTRAINT ck_product_variants_sale_window CHECK (
        sale_starts_at IS NULL OR sale_ends_at IS NULL OR sale_starts_at < sale_ends_at),
    CONSTRAINT ck_product_variants_window_needs_sale CHECK (
        sale_price IS NOT NULL OR (sale_starts_at IS NULL AND sale_ends_at IS NULL))
);
