package com.fashionshop.inventory.infrastructure.persistence;

import com.fashionshop.inventory.application.dto.LedgerLineView;
import com.fashionshop.inventory.application.dto.LedgerPosition;
import com.fashionshop.inventory.application.port.driven.StockReadPort;
import com.fashionshop.inventory.domain.valueobject.StockLevel;
import com.fashionshop.shared.domain.SkuId;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * The ledger is read with a keyset, not an offset: lines keep arriving at the top while someone pages down,
 * and an offset would then show a line twice (lesson G4.01 8.2). {@code ix_stock_movements_sku_occurred} is in
 * the same order as the query.
 */
@Component
class StockReadQueries implements StockReadPort {

    private static final String LINE = "SELECT id, change, on_hand_after, reason, note, actor, occurred_at"
            + " FROM inventory.stock_movements WHERE sku_id = :sku";
    private static final String NEWEST_FIRST = " ORDER BY occurred_at DESC, id DESC LIMIT :limit";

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
    public List<LedgerLineView> ledger(SkuId sku, @Nullable LedgerPosition after, int limit) {
        if (after == null) {
            return jdbc.sql(LINE + NEWEST_FIRST)
                    .param("sku", sku.value())
                    .param("limit", limit)
                    .query(StockReadQueries::line)
                    .list();
        }
        // A row comparison, so the index can start right after the cursor instead of filtering every line.
        return jdbc.sql(LINE + " AND (occurred_at, id) < (:at, :id)" + NEWEST_FIRST)
                .param("sku", sku.value())
                .param("at", OffsetDateTime.ofInstant(after.at(), ZoneOffset.UTC))
                .param("id", after.id())
                .param("limit", limit)
                .query(StockReadQueries::line)
                .list();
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
