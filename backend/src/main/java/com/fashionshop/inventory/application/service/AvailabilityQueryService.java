package com.fashionshop.inventory.application.service;

import com.fashionshop.catalog.CatalogApi;
import com.fashionshop.catalog.SkuLabel;
import com.fashionshop.inventory.application.dto.AvailabilityView;
import com.fashionshop.inventory.application.dto.SizeAvailabilityView;
import com.fashionshop.inventory.application.port.driven.StockReadPort;
import com.fashionshop.inventory.application.port.driving.AvailabilityQueryUseCase;
import com.fashionshop.inventory.domain.exception.InventoryException;
import com.fashionshop.inventory.domain.model.StockStatus;
import com.fashionshop.inventory.domain.valueobject.CustomerLowStockThreshold;
import com.fashionshop.shared.security.Permissions;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * INV-11, INV-12. Two queries whatever the number of sizes: the catalog lists the sizes on sale, then one read
 * gives all their stock. A size never received has no stock row and so is out of stock.
 */
@Service
@Transactional(readOnly = true)
@PreAuthorize(Permissions.PUBLIC)
class AvailabilityQueryService implements AvailabilityQueryUseCase {

    private final CatalogApi catalog;
    private final StockReadPort stock;
    private final CustomerLowStockThreshold threshold;

    AvailabilityQueryService(CatalogApi catalog, StockReadPort stock, CustomerLowStockThreshold threshold) {
        this.catalog = catalog;
        this.stock = stock;
        this.threshold = threshold;
    }

    /**
     * A colourway with no size on sale is answered as unknown: the shop does not show it, so telling a draft
     * from a missing code would only leak what is being prepared.
     */
    @Override
    public AvailabilityView getAvailability(String variantCode) {
        var sizes = catalog.sizesOnSale(variantCode);
        if (sizes.isEmpty()) {
            throw InventoryException.variantNotFound(variantCode);
        }
        var levels = stock.levels(sizes.stream().map(SkuLabel::id).toList());
        return new AvailabilityView(
                variantCode,
                sizes.stream()
                        .map(size -> {
                            var level = levels.get(size.id());
                            var available = level == null ? 0 : level.available();
                            return new SizeAvailabilityView(
                                    size.code(),
                                    size.size(),
                                    StockStatus.of(available, threshold.value()).name());
                        })
                        .toList());
    }
}
