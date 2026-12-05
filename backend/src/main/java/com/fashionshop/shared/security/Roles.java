package com.fashionshop.shared.security;

/** Role names (BR-54). Use cases ask for a {@link Permissions} entry, not a role (lesson G8.03 4.1). */
public final class Roles {

    public static final String ADMIN = "ADMIN";
    public static final String STAFF = "STAFF";
    public static final String CUSTOMER = "CUSTOMER";

    private Roles() {}
}
