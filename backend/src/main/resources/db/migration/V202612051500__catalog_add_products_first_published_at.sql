-- CAT-19: when a product first went on sale. "Newest" (BRW-07) sorts by it, so a product archived and
-- published again keeps its place instead of jumping to the top.
ALTER TABLE catalog.products
    ADD COLUMN first_published_at TIMESTAMPTZ; -- NULL exactly while the product is a draft

-- Every product that has left DRAFT went through publishing (archiving starts from ACTIVE only), and no
-- product goes back to DRAFT. The domain checks the same rule; this keeps hand-written SQL honest too.
ALTER TABLE catalog.products
    ADD CONSTRAINT ck_products_first_published_at
        CHECK ((status = 'DRAFT') = (first_published_at IS NULL));
