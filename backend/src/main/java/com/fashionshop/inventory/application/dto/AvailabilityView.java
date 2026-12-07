package com.fashionshop.inventory.application.dto;

import java.util.List;

/** INV-11: whether each size of a colourway can be bought, in the catalog's size order. Never a number. */
public record AvailabilityView(String variantCode, List<SizeAvailabilityView> sizes) {

    public AvailabilityView {
        sizes = List.copyOf(sizes);
    }
}
