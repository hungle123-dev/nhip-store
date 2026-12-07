package com.fashionshop.inventory.application.port.driving;

import com.fashionshop.inventory.application.dto.AvailabilityView;

/** The shop's read of stock: open to anyone, so it answers with a status per size, never a count (INV-11, 12). */
public interface AvailabilityQueryUseCase {

    /** 404 when the colourway is unknown or its product is not on sale (draft or archived). */
    AvailabilityView getAvailability(String variantCode);
}
