-- Category tree by product type, at most two levels: group (giay) → type (giay/chay-bo).
-- Gender is NOT part of the tree; it is an attribute of the product (ADR-0008).
-- Categories are reference data owned by the catalog module (lesson G4.08 9).
CREATE SCHEMA IF NOT EXISTS catalog;

CREATE TABLE catalog.categories
(
    id         UUID    NOT NULL,
    parent_id  UUID,
    slug       TEXT    NOT NULL,
    path       TEXT    NOT NULL,
    name       TEXT    NOT NULL,
    sort_order INTEGER NOT NULL,
    CONSTRAINT pk_categories PRIMARY KEY (id),
    CONSTRAINT fk_categories_parent_id FOREIGN KEY (parent_id) REFERENCES catalog.categories (id),
    CONSTRAINT ux_categories_path UNIQUE (path),
    CONSTRAINT ck_categories_slug CHECK (slug ~ '^[a-z0-9]+(-[a-z0-9]+)*$'),
    -- Two levels: a root has no parent and a one-segment path; a child has a parent and two segments.
    CONSTRAINT ck_categories_depth CHECK (
        (parent_id IS NULL AND path = slug)
            OR (parent_id IS NOT NULL AND path ~ '^[a-z0-9-]+/[a-z0-9-]+$' AND path LIKE '%/' || slug))
);

-- No index on parent_id: the whole tree (~20 rows) is always read at once, and categories are
-- never deleted, so neither lookups nor cascades need one (lesson G4.05 10.4, 13.1).
