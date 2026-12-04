package com.fashionshop.catalog.domain.exception;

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
}
