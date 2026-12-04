package com.fashionshop.catalog.domain.valueobject;

import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * A size to add to a colourway.
 *
 * @param sizeOrder sorts sizes the way people read them: S &lt; M &lt; L and 39 &lt; 40 &lt; 41
 * @param gtin the barcode (GTIN-8 to GTIN-14), {@code null} until it is known
 */
public record SkuSpec(
        SizeLabel size, int sizeOrder, @Nullable String gtin) {

    public static final String GTIN_PATTERN = "^[0-9]{8,14}$";
    private static final Pattern GTIN = Pattern.compile(GTIN_PATTERN);

    public SkuSpec {
        if (sizeOrder < 0) {
            throw new IllegalArgumentException("sizeOrder cannot be negative: " + sizeOrder);
        }
        if (gtin != null && !GTIN.matcher(gtin).matches()) {
            throw new IllegalArgumentException("Not a GTIN: " + gtin);
        }
    }
}
