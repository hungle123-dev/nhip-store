package com.fashionshop.inventory.application.dto;

/** INV-10: one page of the low-stock list, numbered from 1. */
public record LowStockQuery(int page, int size) {}
