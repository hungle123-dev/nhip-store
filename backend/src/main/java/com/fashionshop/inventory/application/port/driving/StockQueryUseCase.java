package com.fashionshop.inventory.application.port.driving;

import com.fashionshop.inventory.application.dto.LedgerPageView;
import com.fashionshop.inventory.application.dto.LedgerQuery;
import com.fashionshop.inventory.application.dto.LowStockQuery;
import com.fashionshop.inventory.application.dto.LowStockView;
import com.fashionshop.inventory.application.dto.StockLevelView;
import com.fashionshop.shared.application.Page;

/** Back-office reads of stock, one method per question (INV-09, INV-10). */
public interface StockQueryUseCase {

    /** The stock of one size now; zero for a size never received, 404 for a code the catalog does not know. */
    StockLevelView getLevel(String skuCode);

    /** A page of one size's ledger, newest first. */
    LedgerPageView listMovements(LedgerQuery query);

    /** Sizes to restock: available at or below the threshold (BR-25 ⚙5), fewest first. */
    Page<LowStockView> listLowStock(LowStockQuery query);
}
