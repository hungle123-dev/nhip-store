package com.fashionshop.inventory.application.port.driving;

import com.fashionshop.inventory.application.dto.LedgerPage;
import com.fashionshop.inventory.application.dto.LedgerQuery;
import com.fashionshop.inventory.application.dto.StockLevelView;

/** Back-office reads of stock, one method per question (INV-09). */
public interface StockQueryUseCase {

    /** The stock of one size now; zero for a size never received, 404 for a code the catalog does not know. */
    StockLevelView getLevel(String skuCode);

    /** A page of one size's ledger, newest first. */
    LedgerPage listMovements(LedgerQuery query);
}
