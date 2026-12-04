-- Aggregate root of the catalog (ADR-0003). `version` is the optimistic lock for admin edits
-- (lesson G4.07 5); every change anywhere in the aggregate bumps it.
CREATE TABLE catalog.products
(
    id                          UUID        NOT NULL,
    slug                        TEXT        NOT NULL,
    name                        TEXT        NOT NULL,
    description                 TEXT        NOT NULL, -- empty while drafting; required to publish
    material                    TEXT        NOT NULL,
    care                        TEXT        NOT NULL,
    category_id                 UUID        NOT NULL,
    gender                      TEXT        NOT NULL,
    sport                       TEXT,                 -- NULL: no sport applies (e.g. a bag)
    status                      TEXT        NOT NULL,
    max_qty_per_order           INTEGER     NOT NULL,
    is_excluded_from_promotions BOOLEAN     NOT NULL,
    created_at                  TIMESTAMPTZ NOT NULL, -- no DEFAULT now(): time comes from the app Clock
    updated_at                  TIMESTAMPTZ NOT NULL,
    version                     BIGINT      NOT NULL,
    CONSTRAINT pk_products PRIMARY KEY (id),
    CONSTRAINT fk_products_category_id FOREIGN KEY (category_id) REFERENCES catalog.categories (id),
    CONSTRAINT ux_products_slug UNIQUE (slug),
    CONSTRAINT ck_products_slug CHECK (slug ~ '^[a-z0-9]+(-[a-z0-9]+)*$'),
    CONSTRAINT ck_products_gender CHECK (gender IN ('MEN', 'WOMEN', 'KIDS', 'UNISEX')),
    CONSTRAINT ck_products_status CHECK (status IN ('DRAFT', 'ACTIVE', 'ARCHIVED')),
    CONSTRAINT ck_products_max_qty_per_order CHECK (max_qty_per_order BETWEEN 1 AND 10) -- BR-10 ceiling
);

-- No index on category_id yet: listing by category reads the search read model (slice 4), and
-- categories are never deleted. Add one when a real query needs it (lesson G4.05 13.1).
