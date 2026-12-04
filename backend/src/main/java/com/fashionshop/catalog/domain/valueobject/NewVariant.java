package com.fashionshop.catalog.domain.valueobject;

import com.fashionshop.catalog.domain.model.ColorFamily;

/** A colourway to add to a product. Its code is fixed for life; name, colour and price can change later. */
public record NewVariant(VariantCode code, String colorName, ColorFamily colorFamily, VariantPrice price) {

    public NewVariant {
        colorName = colorName.strip();
        if (colorName.isEmpty()) {
            throw new IllegalArgumentException("A colourway needs a colour name");
        }
    }
}
