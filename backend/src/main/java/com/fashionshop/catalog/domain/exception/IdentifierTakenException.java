package com.fashionshop.catalog.domain.exception;

import com.fashionshop.catalog.domain.valueobject.Slug;
import com.fashionshop.catalog.domain.valueobject.VariantCode;
import com.fashionshop.shared.domain.DomainException;
import java.util.Map;

/**
 * A slug, code, GTIN, colour or size that must be unique is already used. Raised by the domain for clashes
 * inside one product, by use cases for clashes with other products, and by the repository when a database
 * unique constraint catches two requests racing past those checks (lesson G4.07 6.4).
 */
public class IdentifierTakenException extends DomainException {

    private static final long serialVersionUID = 1L;

    public IdentifierTakenException(CatalogErrorCode error, String message, String value) {
        super(error, message, Map.of("value", value));
    }

    public IdentifierTakenException(CatalogErrorCode error, String message) {
        super(error, message, Map.of());
    }

    /** The URL name is used by another product. */
    public static IdentifierTakenException slug(Slug slug) {
        return new IdentifierTakenException(
                CatalogErrorCode.SLUG_TAKEN, "Đường dẫn " + slug + " đã được dùng.", slug.value());
    }

    /** The colourway code is used anywhere in the catalog (it is part of the product URL). */
    public static IdentifierTakenException variantCode(VariantCode code) {
        return new IdentifierTakenException(
                CatalogErrorCode.VARIANT_CODE_TAKEN, "Mã phối màu " + code + " đã được dùng.", code.value());
    }

    /** The barcode belongs to another size, in this product or another. */
    public static IdentifierTakenException gtin(String gtin) {
        return new IdentifierTakenException(CatalogErrorCode.GTIN_TAKEN, "Mã vạch " + gtin + " đã được dùng.", gtin);
    }
}
