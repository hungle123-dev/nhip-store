package com.fashionshop.inventory.infrastructure.web;

import com.fashionshop.inventory.application.dto.RecordStockMovementCommand;
import com.fashionshop.inventory.application.port.driving.RecordStockMovementUseCase;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Back-office stock (US-23), by SKU code as printed on the label. No {@code If-Match}: a stock change adds to
 * the total rather than overwriting it, so two people changing the same size at once are both right (INV-06).
 */
@RestController
@Tag(name = "Admin stock")
@RequestMapping("/api/v1/admin/stock/{skuCode}")
class StockAdminController {

    private final RecordStockMovementUseCase recordMovement;

    StockAdminController(RecordStockMovementUseCase recordMovement) {
        this.recordMovement = recordMovement;
    }

    /**
     * INV-01, INV-02: receiving and adjusting are one endpoint, told apart by {@code reason}. 201 with the new
     * stock; 404 for an unknown size, 422 when the change breaks a rule.
     */
    @PostMapping("/movements")
    ResponseEntity<StockMovementResponse> record(
            @PathVariable String skuCode, @Valid @RequestBody StockMovementRequest request, Principal user) {
        var command = new RecordStockMovementCommand(
                skuCode, request.change(), request.reason().name(), request.note(), user.getName());
        var view = recordMovement.execute(command);
        return ResponseEntity.status(HttpStatus.CREATED).body(StockMovementResponse.from(view));
    }
}
