-- INV-09: one size's ledger, newest first, a page at a time. The index is in the order of the query, so each page
-- is a short walk from the cursor position, however deep (lesson G4.05 5.4, G4.01 8.3). It also serves the
-- foreign key's lookups by sku_id.
CREATE INDEX ix_stock_movements_sku_occurred ON inventory.stock_movements (sku_id, occurred_at DESC, id DESC);
