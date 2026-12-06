package com.fashionshop.inventory.application.port.driving;

import com.fashionshop.inventory.application.dto.RecordStockMovementCommand;
import com.fashionshop.inventory.application.dto.StockMovementView;
import com.fashionshop.shared.application.UseCase;

/** INV-01 → INV-05, INV-08: receive or adjust stock of a size, with a reason, leaving a ledger line. */
public interface RecordStockMovementUseCase extends UseCase<RecordStockMovementCommand, StockMovementView> {}
