package com.fashionshop.inventory.infrastructure.web;

import com.fashionshop.inventory.application.dto.LedgerQuery;
import com.fashionshop.inventory.application.port.driving.StockQueryUseCase;
import com.fashionshop.shared.web.CursorResponse;
import com.fashionshop.shared.web.Cursors;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.jspecify.annotations.Nullable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Back-office reads of one size's stock (INV-09). The writes are in {@link StockAdminController}. */
@RestController
@Tag(name = "Admin stock")
@RequestMapping("/api/v1/admin/stock/{skuCode}")
class StockQueryController {

    private final StockQueryUseCase stockQuery;

    StockQueryController(StockQueryUseCase stockQuery) {
        this.stockQuery = stockQuery;
    }

    /** On hand, reserved and available now; all zero for a size never received, 404 for an unknown code. */
    @GetMapping
    StockLevelResponse level(@PathVariable String skuCode) {
        return StockLevelResponse.from(stockQuery.getLevel(skuCode));
    }

    /**
     * The ledger, newest first, {@code limit} lines at a time (default 20, at most 100). Send the
     * {@code nextCursor} of one page to get the next; it is absent on the last page.
     */
    @GetMapping("/movements")
    CursorResponse<LedgerLineResponse> movements(
            @PathVariable String skuCode,
            @Parameter(description = "The nextCursor of the previous page; leave out for the newest lines")
                    @RequestParam(name = Cursors.PARAMETER, required = false)
                    @Nullable
                    String cursor,
            @RequestParam(required = false) @Nullable Integer limit) {
        var page = stockQuery.listMovements(new LedgerQuery(
                skuCode, LedgerCursorParam.decode(cursor), limit == null ? LedgerQuery.DEFAULT_LIMIT : limit));
        return new CursorResponse<>(
                page.lines().stream().map(LedgerLineResponse::from).toList(), LedgerCursorParam.encode(page.next()));
    }
}
