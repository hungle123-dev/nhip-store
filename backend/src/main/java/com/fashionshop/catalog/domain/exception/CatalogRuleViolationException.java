package com.fashionshop.catalog.domain.exception;

import com.fashionshop.shared.domain.DomainException;
import java.util.Map;

/** Well-formed input that breaks a catalog rule (BR-02 prices, BR-10 limits, slug lock…). */
public class CatalogRuleViolationException extends DomainException {

    private static final long serialVersionUID = 1L;

    public CatalogRuleViolationException(CatalogErrorCode error, String message, Map<String, Object> arguments) {
        super(error, message, arguments);
    }
}
