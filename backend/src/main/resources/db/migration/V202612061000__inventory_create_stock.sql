-- Stock of each size (US-23). The size lives in the catalog; this module knows it by ID only, with no
-- foreign key across modules (ADR-0001, ADR-0013).
CREATE SCHEMA IF NOT EXISTS inventory;

-- One row per size that has ever had stock; a size with no row has nothing on hand. on_hand is the running
-- total of the ledger below, kept so reads do not sum the whole ledger (lesson G0.17 5.8).
CREATE TABLE inventory.stock_items
(
    sku_id   UUID    NOT NULL,
    on_hand  INTEGER NOT NULL,
    reserved INTEGER NOT NULL, -- held for unfinished orders (from M3); available = on_hand - reserved
    CONSTRAINT pk_stock_items PRIMARY KEY (sku_id),
    -- INV-04 is checked in the UPDATE itself; this is the net under it, for SQL written by hand.
    CONSTRAINT ck_stock_items_levels CHECK (reserved >= 0 AND on_hand >= reserved)
);

-- INV-05: every change, written in the same transaction as the change to stock_items.
CREATE TABLE inventory.stock_movements
(
    id            UUID        NOT NULL, -- UUIDv7: ordered by creation
    sku_id        UUID        NOT NULL,
    change        INTEGER     NOT NULL,
    on_hand_after INTEGER     NOT NULL,
    reason        TEXT        NOT NULL,
    note          TEXT,
    actor         TEXT        NOT NULL,
    occurred_at   TIMESTAMPTZ NOT NULL, -- no DEFAULT now(): time comes from the app Clock
    CONSTRAINT pk_stock_movements PRIMARY KEY (id),
    CONSTRAINT fk_stock_movements_sku_id FOREIGN KEY (sku_id) REFERENCES inventory.stock_items (sku_id),
    CONSTRAINT ck_stock_movements_change CHECK (change <> 0),
    CONSTRAINT ck_stock_movements_reason
        CHECK (reason IN ('RECEIPT', 'STOCKTAKE', 'DAMAGED', 'RETURNED', 'OTHER')),
    CONSTRAINT ck_stock_movements_note CHECK (reason <> 'OTHER' OR note IS NOT NULL)
);

-- The ledger is append-only (INV-05). The application has no use case to change it; this stops a script
-- written by hand too.
CREATE FUNCTION inventory.refuse_stock_movement_change() RETURNS trigger
    LANGUAGE plpgsql AS
$$
BEGIN
    RAISE EXCEPTION 'inventory.stock_movements is append-only (INV-05)' USING ERRCODE = 'restrict_violation';
END
$$;

CREATE TRIGGER trg_stock_movements_append_only
    BEFORE UPDATE OR DELETE ON inventory.stock_movements
    FOR EACH ROW EXECUTE FUNCTION inventory.refuse_stock_movement_change();

CREATE TRIGGER trg_stock_movements_no_truncate
    BEFORE TRUNCATE ON inventory.stock_movements
    FOR EACH STATEMENT EXECUTE FUNCTION inventory.refuse_stock_movement_change();
