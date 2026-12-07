package com.fashionshop.inventory.application.port.driven;

import com.fashionshop.inventory.application.dto.LedgerLineView;
import com.fashionshop.inventory.application.dto.LedgerPosition;
import com.fashionshop.inventory.domain.valueobject.StockLevel;
import com.fashionshop.shared.domain.SkuId;
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/** Port: reads of stock for the back office (INV-09), answered straight from SQL, not through the domain. */
public interface StockReadPort {

    /** Empty when the size has never been received. */
    Optional<StockLevel> level(SkuId sku);

    /** Up to {@code limit} lines newest first, starting after {@code after} (or from the newest when null). */
    List<LedgerLineView> ledger(SkuId sku, @Nullable LedgerPosition after, int limit);
}
