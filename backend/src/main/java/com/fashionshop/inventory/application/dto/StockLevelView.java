package com.fashionshop.inventory.application.dto;

/** INV-09: the stock of one size now. A size never received has nothing on hand. */
public record StockLevelView(String skuCode, int onHand, int reserved, int available) {}
