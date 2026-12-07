package com.fashionshop.inventory.infrastructure.web;

import com.fashionshop.inventory.application.dto.LowStockQuery;
import com.fashionshop.inventory.application.port.driving.StockQueryUseCase;
import com.fashionshop.shared.web.PageQuery;
import com.fashionshop.shared.web.PageResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.jspecify.annotations.Nullable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * INV-10: the sizes to restock. Page numbers rather than a cursor: it is a short list read as a whole to plan a
 * purchase, and the total is what the back office wants to see first. {@code /stock/low} is matched before
 * {@code /stock/{skuCode}}, a fixed path winning over a variable one.
 */
@RestController
@Tag(name = "Admin stock")
class LowStockController {

    private final StockQueryUseCase stockQuery;

    LowStockController(StockQueryUseCase stockQuery) {
        this.stockQuery = stockQuery;
    }

    /** Available at or below the threshold (BR-25 ⚙5), fewest first; sizes never received are not listed. */
    @GetMapping("/api/v1/admin/stock/low")
    PageResponse<LowStockResponse> lowStock(
            @RequestParam(required = false) @Nullable Integer page,
            @RequestParam(required = false) @Nullable Integer size) {
        var paging = PageQuery.of(page, size);
        return PageResponse.from(stockQuery.listLowStock(new LowStockQuery(paging.page(), paging.size())))
                .map(LowStockResponse::from);
    }
}
