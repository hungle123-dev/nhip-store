package com.fashionshop.inventory.infrastructure.persistence;

import com.fashionshop.inventory.application.dto.LedgerCursor;
import com.fashionshop.inventory.application.dto.LedgerLineView;
import com.fashionshop.inventory.application.port.driven.StockReadPort;
import com.fashionshop.inventory.domain.valueobject.StockLevel;
import com.fashionshop.shared.application.Page;
import com.fashionshop.shared.application.PageRequest;
import com.fashionshop.shared.domain.SkuId;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * The ledger is read with a keyset, not an offset: lines keep arriving at the top while someone pages down,
 * and an offset would then show a line twice. {@code ix_stock_movements_sku_occurred} is in
 * the same order as the query.
 */
@Component
class StockReadQueries implements StockReadPort {

    private static final String LINE = "SELECT id, change, on_hand_after, reason, note, actor, occurred_at"
            + " FROM inventory.stock_movements WHERE sku_id = :sku";
    private static final String NEWEST_FIRST = " ORDER BY occurred_at DESC, id DESC LIMIT :limit";
    // A row comparison, so the index can start right after the cursor instead of filtering every line.
    static final String LEDGER_AFTER = LINE + " AND (occurred_at, id) < (:at, :id)" + NEWEST_FIRST;
    static final String LOW_STOCK = "SELECT sku_id, on_hand, reserved FROM inventory.stock_items"
            + " WHERE on_hand - reserved <= :threshold"
            + " ORDER BY on_hand - reserved, sku_id LIMIT :size OFFSET :offset";

    private final JdbcClient jdbc;

    StockReadQueries(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<StockLevel> level(SkuId sku) {
        return jdbc.sql("SELECT on_hand, reserved FROM inventory.stock_items WHERE sku_id = ?")
                .param(sku.value())
                .query((rs, row) -> new StockLevel(rs.getInt("on_hand"), rs.getInt("reserved")))
                .optional();
    }

    @Override
    public Map<SkuId, StockLevel> levels(Collection<SkuId> skus) {
        var ids = skus.stream().map(SkuId::value).toArray(UUID[]::new);
        return jdbc
                .sql("SELECT sku_id, on_hand, reserved FROM inventory.stock_items WHERE sku_id = ANY(?)")
                .param(ids)
                .query((rs, row) -> Map.entry(
                        new SkuId(rs.getObject("sku_id", UUID.class)),
                        new StockLevel(rs.getInt("on_hand"), rs.getInt("reserved"))))
                .list()
                .stream()
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    @Override
    public List<LedgerLineView> ledger(SkuId sku, @Nullable LedgerCursor after, int limit) {
        if (after == null) {
            return jdbc.sql(LINE + NEWEST_FIRST)
                    .param("sku", sku.value())
                    .param("limit", limit)
                    .query(StockReadQueries::line)
                    .list();
        }
        return jdbc.sql(LEDGER_AFTER)
                .param("sku", sku.value())
                .param("at", OffsetDateTime.ofInstant(after.at(), ZoneOffset.UTC))
                .param("id", after.id())
                .param("limit", limit)
                .query(StockReadQueries::line)
                .list();
    }

    /**
     * {@code on_hand - reserved} is written exactly as in {@code ix_stock_items_available}: the planner matches
     * an expression index only on the same expression, so {@code reserved - on_hand >= -5} would scan the table.
     */
    @Override
    public Page<LowStockRow> lowStock(int threshold, PageRequest page) {
        var rows = jdbc.sql(LOW_STOCK)
                .param("threshold", threshold)
                .param("size", page.size())
                .param("offset", page.offset())
                .query((rs, row) -> new LowStockRow(
                        new SkuId(rs.getObject("sku_id", UUID.class)),
                        new StockLevel(rs.getInt("on_hand"), rs.getInt("reserved"))))
                .list();
        var total = jdbc.sql("SELECT COUNT(*) FROM inventory.stock_items WHERE on_hand - reserved <= ?")
                .param(threshold)
                .query(Long.class)
                .single();
        return page.page(rows, total);
    }

    private static LedgerLineView line(ResultSet rs, int row) throws SQLException {
        return new LedgerLineView(
                rs.getObject("id", UUID.class),
                rs.getInt("change"),
                rs.getInt("on_hand_after"),
                rs.getString("reason"),
                rs.getString("note"),
                rs.getString("actor"),
                rs.getObject("occurred_at", OffsetDateTime.class).toInstant());
    }
}
