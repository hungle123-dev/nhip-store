package com.fashionshop.inventory.application.service;

import com.fashionshop.catalog.CatalogApi;
import com.fashionshop.inventory.application.dto.RecordStockMovementCommand;
import com.fashionshop.inventory.application.dto.StockMovementView;
import com.fashionshop.inventory.application.port.driven.StockRepositoryPort;
import com.fashionshop.inventory.application.port.driving.RecordStockMovementUseCase;
import com.fashionshop.inventory.domain.exception.InventoryException;
import com.fashionshop.inventory.domain.model.MovementReason;
import com.fashionshop.inventory.domain.model.StockMovement;
import com.fashionshop.inventory.domain.valueobject.StockChange;
import com.fashionshop.shared.application.IdempotencyStore;
import com.fashionshop.shared.application.IdempotentRequest;
import com.fashionshop.shared.domain.UuidV7;
import com.fashionshop.shared.security.Permissions;
import java.time.Clock;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * INV-01 → INV-05, INV-08. Unlike a product edit there is no load-change-save of an aggregate: the rule "never
 * below what is reserved" can only be checked safely by the database, in the same statement that writes
 * (lesson G4.07 4, ADR-0013). The size in the URL is checked first (404), then the change itself (422).
 *
 * <p>INV-07: the whole change runs once per idempotency key. The key is claimed in this transaction, so it is
 * kept only if the change is (ADR-0014): a retry after a 404 or a 422 simply runs again.
 */
@Service
@Transactional
@PreAuthorize(Permissions.INVENTORY_WRITE)
class RecordStockMovementService implements RecordStockMovementUseCase {

    static final String OPERATION = "inventory.record-stock-movement";

    private final CatalogApi catalog;
    private final StockRepositoryPort stock;
    private final IdempotencyStore idempotency;
    private final Clock clock;

    RecordStockMovementService(
            CatalogApi catalog, StockRepositoryPort stock, IdempotencyStore idempotency, Clock clock) {
        this.catalog = catalog;
        this.stock = stock;
        this.idempotency = idempotency;
        this.clock = clock;
    }

    @Override
    public StockMovementView execute(RecordStockMovementCommand command) {
        var request = IdempotentRequest.of(
                command.actor(),
                command.idempotencyKey(),
                OPERATION,
                command.skuCode(),
                command.change(),
                command.reason(),
                command.note());
        return idempotency.once(request, StockMovementView.class, () -> record(command));
    }

    private StockMovementView record(RecordStockMovementCommand command) {
        var sku = catalog.findByCode(command.skuCode())
                .orElseThrow(() -> InventoryException.skuNotFound(command.skuCode()));
        var change = new StockChange(command.change(), MovementReason.valueOf(command.reason()), command.note());
        var movement = new StockMovement(UuidV7.generate(clock), sku, change, command.actor(), clock.instant());
        var level = stock.apply(movement)
                .orElseThrow(() -> InventoryException.belowReserved(command.skuCode(), command.change()));
        return new StockMovementView(
                movement.id(),
                command.skuCode(),
                change.delta(),
                change.reason().name(),
                change.note(),
                movement.actor(),
                movement.at(),
                level.onHand(),
                level.reserved(),
                level.available());
    }
}
