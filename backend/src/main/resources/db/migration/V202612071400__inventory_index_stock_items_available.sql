-- INV-10: sizes whose available stock is at or below a threshold, fewest first. The condition is on an
-- expression, so an index on on_hand or reserved alone cannot serve it; this one is on the expression itself
-- (lesson G4.05 7.3). Queries must write it exactly as here, on_hand - reserved, for the planner to match it.
CREATE INDEX ix_stock_items_available ON inventory.stock_items ((on_hand - reserved), sku_id);
