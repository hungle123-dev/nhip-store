package com.fashionshop.inventory.infrastructure.web;

import com.fashionshop.inventory.application.dto.RecordStockMovementCommand;
import com.fashionshop.inventory.application.port.driving.RecordStockMovementUseCase;
import com.fashionshop.shared.web.IdempotencyKeys;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.security.Principal;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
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
     *
     * <p>INV-07: a retry with the same {@code Idempotency-Key} gets the first answer back, the same 201 and body,
     * and changes nothing. Required, because pressing "Save" twice would otherwise receive the goods twice.
     */
    @PostMapping("/movements")
    ResponseEntity<StockMovementResponse> record(
            @PathVariable String skuCode,
            @Parameter(required = true, description = "A UUID made once per change and sent again on every retry")
                    @RequestHeader(name = IdempotencyKeys.HEADER, required = false)
                    @Nullable
                    String idempotencyKey,
            @Valid @RequestBody StockMovementRequest request,
            Principal user) {
        var command = new RecordStockMovementCommand(
                skuCode,
                request.change(),
                request.reason().name(),
                request.note(),
                user.getName(),
                IdempotencyKeys.require(idempotencyKey));
        var view = recordMovement.execute(command);
        return ResponseEntity.status(HttpStatus.CREATED).body(StockMovementResponse.from(view));
    }
}
