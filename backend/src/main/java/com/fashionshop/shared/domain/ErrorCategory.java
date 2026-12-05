package com.fashionshop.shared.domain;

/** The kind of business failure, independent of any transport. The web layer maps it to HTTP. */
public enum ErrorCategory {
    /** The thing named in the request does not exist. */
    NOT_FOUND,
    /** The request is valid but clashes with the current state (sold out, slug already used). */
    CONFLICT,
    /** Well-formed input that breaks a business rule (sale price above list price). */
    RULE_VIOLATION,
    /** The caller edited an outdated version of the data (optimistic locking). */
    STALE_VERSION,
    /** An uploaded file is of a kind the system does not take, judged by its content (an HTML page as a photo). */
    UNSUPPORTED_CONTENT
}
