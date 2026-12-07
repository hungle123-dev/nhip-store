package com.fashionshop.inventory.application.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Where a page of the ledger stopped: the last line shown. Two lines can share a time, so the ID breaks the tie
 * and the order is total (lesson G4.01 8.3).
 */
public record LedgerPosition(Instant at, UUID id) {}
