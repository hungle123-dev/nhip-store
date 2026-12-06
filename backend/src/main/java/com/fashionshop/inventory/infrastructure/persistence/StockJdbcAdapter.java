package com.fashionshop.inventory.infrastructure.persistence;

import com.fashionshop.inventory.application.port.driven.StockRepositoryPort;
import com.fashionshop.inventory.domain.model.StockMovement;
import com.fashionshop.inventory.domain.valueobject.StockLevel;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Plain SQL rather than JPA: the whole point is a single conditional UPDATE, which an entity load-and-save
 * cannot express (lesson G4.07 4). Runs in the use case's transaction.
 */
@Component
class StockJdbcAdapter implements StockRepositoryPort {

    private final JdbcClient jdbc;

    StockJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<StockLevel> apply(StockMovement movement) {
        var sku = movement.sku().value();
        var delta = movement.change().delta();
        // A size with no row has nothing on hand. Two first receipts racing here are fine: one inserts, the
        // other does nothing, and both go on to the UPDATE below.
        jdbc.sql("INSERT INTO inventory.stock_items (sku_id, on_hand, reserved) VALUES (?, 0, 0)"
                        + " ON CONFLICT (sku_id) DO NOTHING")
                .param(sku)
                .update();
        // Check and write in one statement, under the row lock: a second change waits for the first to commit
        // and then adds to the new total (INV-06). No row back means INV-04 refused it (lesson G4.07 4.4).
        var level = jdbc.sql("UPDATE inventory.stock_items SET on_hand = on_hand + :delta"
                        + " WHERE sku_id = :sku AND on_hand + :delta >= reserved"
                        + " RETURNING on_hand, reserved")
                .param("delta", delta)
                .param("sku", sku)
                .query((rs, row) -> new StockLevel(rs.getInt("on_hand"), rs.getInt("reserved")))
                .optional();
        level.ifPresent(after -> appendToLedger(movement, after));
        return level;
    }

    private void appendToLedger(StockMovement movement, StockLevel after) {
        var change = movement.change();
        jdbc.sql("INSERT INTO inventory.stock_movements"
                        + " (id, sku_id, change, on_hand_after, reason, note, actor, occurred_at)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?, ?)")
                .params(
                        movement.id(),
                        movement.sku().value(),
                        change.delta(),
                        after.onHand(),
                        change.reason().name(),
                        change.note(),
                        movement.actor(),
                        OffsetDateTime.ofInstant(movement.at(), ZoneOffset.UTC))
                .update();
    }
}
