package com.fashionshop.inventory.application.service;

import com.fashionshop.catalog.CatalogApi;
import com.fashionshop.inventory.application.dto.LedgerPageView;
import com.fashionshop.inventory.application.dto.LedgerQuery;
import com.fashionshop.inventory.application.dto.LowStockQuery;
import com.fashionshop.inventory.application.dto.LowStockView;
import com.fashionshop.inventory.application.dto.StockLevelView;
import com.fashionshop.inventory.application.port.driven.StockReadPort;
import com.fashionshop.inventory.application.port.driving.StockQueryUseCase;
import com.fashionshop.inventory.domain.exception.InventoryException;
import com.fashionshop.inventory.domain.valueobject.LowStockThreshold;
import com.fashionshop.inventory.domain.valueobject.StockLevel;
import com.fashionshop.shared.application.Page;
import com.fashionshop.shared.domain.SkuId;
import com.fashionshop.shared.security.Permissions;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** INV-09, INV-10. The size is looked up in the catalog first, as for a change (INV-08): an unknown code is 404. */
@Service
@Transactional(readOnly = true)
@PreAuthorize(Permissions.INVENTORY_READ)
class StockQueryService implements StockQueryUseCase {

    private static final StockLevel NOTHING_RECEIVED = new StockLevel(0, 0);

    private final CatalogApi catalog;
    private final StockReadPort stock;
    private final LowStockThreshold threshold;

    StockQueryService(CatalogApi catalog, StockReadPort stock, LowStockThreshold threshold) {
        this.catalog = catalog;
        this.stock = stock;
        this.threshold = threshold;
    }

    @Override
    public StockLevelView getLevel(String skuCode) {
        var level = stock.level(sku(skuCode)).orElse(NOTHING_RECEIVED);
        return new StockLevelView(skuCode, level.onHand(), level.reserved(), level.available());
    }

    /** One line more than asked tells whether there is a next page, without counting the whole ledger. */
    @Override
    public LedgerPageView listMovements(LedgerQuery query) {
        var lines = stock.ledger(sku(query.skuCode()), query.after(), query.limit() + 1);
        if (lines.size() <= query.limit()) {
            return new LedgerPageView(lines, null);
        }
        var page = lines.subList(0, query.limit());
        return new LedgerPageView(page, page.getLast().position());
    }

    /** The catalog names the whole page's sizes in one call, not one call per row. */
    @Override
    public Page<LowStockView> listLowStock(LowStockQuery query) {
        var rows = stock.lowStock(threshold.value(), query.page(), query.size());
        var labels = catalog.describe(
                rows.items().stream().map(StockReadPort.LowStockRow::sku).toList());
        return rows.map(row -> {
            var label = labels.get(row.sku());
            var level = row.level();
            return label == null
                    ? new LowStockView(null, null, null, null, level.onHand(), level.reserved(), level.available())
                    : new LowStockView(
                            label.code(),
                            label.productName(),
                            label.colorName(),
                            label.size(),
                            level.onHand(),
                            level.reserved(),
                            level.available());
        });
    }

    private SkuId sku(String code) {
        return catalog.findByCode(code).orElseThrow(() -> InventoryException.skuNotFound(code));
    }
}
