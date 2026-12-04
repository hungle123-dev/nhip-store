package com.fashionshop.shared.security;

/** Role names used in {@code @PreAuthorize} expressions (architecture.md 9, BR-50..54). */
public final class Roles {

    public static final String ADMIN = "ADMIN";
    public static final String STAFF = "STAFF";
    public static final String CUSTOMER = "CUSTOMER";

    /** Back-office access: catalog, stock and order management. */
    public static final String BACK_OFFICE = "hasAnyRole('ADMIN', 'STAFF')";

    private Roles() {}
}
