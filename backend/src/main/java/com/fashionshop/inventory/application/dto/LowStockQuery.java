package com.fashionshop.inventory.application.dto;

import com.fashionshop.shared.application.PageRequest;

/** INV-10: one page of the low-stock list. */
public record LowStockQuery(PageRequest page) {}
