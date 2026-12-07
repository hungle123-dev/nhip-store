package com.fashionshop.inventory.infrastructure.web;

import com.fashionshop.inventory.application.dto.AvailabilityView;
import java.util.List;

/** INV-11: the sizes of one colourway and whether each can be bought. No count: see INV-12. */
record AvailabilityResponse(String variantCode, List<Size> sizes) {

    static AvailabilityResponse from(AvailabilityView view) {
        return new AvailabilityResponse(
                view.variantCode(),
                view.sizes().stream()
                        .map(size -> new Size(size.skuCode(), size.size(), ApiStockStatus.valueOf(size.status())))
                        .toList());
    }

    record Size(String skuCode, String size, ApiStockStatus status) {}
}
