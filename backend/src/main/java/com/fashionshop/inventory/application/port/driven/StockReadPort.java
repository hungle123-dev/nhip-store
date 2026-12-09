package com.fashionshop.inventory.application.port.driven;

import com.fashionshop.inventory.application.dto.LedgerCursor;
import com.fashionshop.inventory.application.dto.LedgerLineView;
import com.fashionshop.inventory.domain.valueobject.StockLevel;
import com.fashionshop.shared.application.Page;
import com.fashionshop.shared.application.PageRequest;
import com.fashionshop.shared.domain.SkuId;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/** Port: reads of stock for the back office (INV-09) and the shop (INV-11), answered straight from SQL, not through the domain. */
public interface StockReadPort {

    /** Empty when the size has never been received. */
    Optional<StockLevel> level(SkuId sku);

    /** INV-11: the stock of several sizes in one query; a size never received has no entry. */
    Map<SkuId, StockLevel> levels(Collection<SkuId> skus);

    /** Up to {@code limit} lines newest first, starting after {@code after} (or from the newest when null). */
    List<LedgerLineView> ledger(SkuId sku, @Nullable LedgerCursor after, int limit);

    /**
     * INV-10: sizes received at least once (Q-S7) with {@code threshold} or fewer available, fewest first, then
     * by ID so the order never ties between pages.
     */
    Page<LowStockRow> lowStock(int threshold, PageRequest page);

    /** A row of the low-stock list before the catalog has named its size. */
    record LowStockRow(SkuId sku, StockLevel level) {}
}
