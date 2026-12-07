package com.fashionshop.inventory.infrastructure.web;

import com.fashionshop.inventory.application.dto.StockLevelView;

/** INV-09: the stock of one size now. */
record StockLevelResponse(String skuCode, int onHand, int reserved, int available) {

    static StockLevelResponse from(StockLevelView view) {
        return new StockLevelResponse(view.skuCode(), view.onHand(), view.reserved(), view.available());
    }
}
