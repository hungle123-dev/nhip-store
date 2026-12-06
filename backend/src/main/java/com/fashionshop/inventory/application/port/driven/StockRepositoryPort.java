package com.fashionshop.inventory.application.port.driven;

import com.fashionshop.inventory.domain.model.StockMovement;
import com.fashionshop.inventory.domain.valueobject.StockLevel;
import java.util.Optional;

/** Port: stock storage. The adapter must keep each call atomic under concurrent calls for the same size. */
public interface StockRepositoryPort {

    /**
     * Adds the movement's change to the stock on hand and appends it to the ledger, in the caller's transaction
     * (INV-05). The check and the write are one step, so two calls at once both count (INV-06).
     *
     * @return the stock after the change, or empty when it would leave less on hand than reserved (INV-04);
     *     nothing is written then
     */
    Optional<StockLevel> apply(StockMovement movement);
}
