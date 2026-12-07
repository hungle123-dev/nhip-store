package com.fashionshop.shared.security;

/**
 * The role → permission table (BR-54), as {@code @PreAuthorize} expressions. Use cases name the permission
 * they need, never a role, so giving a role more or less power changes this file only (lesson G8.03 4.1).
 *
 * <pre>
 * permission       ADMIN  STAFF  CUSTOMER
 * CATALOG_READ       ✔      ✔       ✘      STAFF looks up SKU codes to receive stock (CAT-27)
 * CATALOG_WRITE      ✔      ✘       ✘      products, colourways, prices, sizes, images, status (CAT-26)
 * INVENTORY_READ     ✔      ✔       ✘      stock levels and the ledger (INV-09)
 * INVENTORY_WRITE    ✔      ✔       ✘      receive and adjust stock (US-23)
 * </pre>
 */
public final class Permissions {

    public static final String CATALOG_READ = "hasAnyRole('" + Roles.ADMIN + "', '" + Roles.STAFF + "')";
    public static final String CATALOG_WRITE = "hasRole('" + Roles.ADMIN + "')";
    public static final String INVENTORY_READ = "hasAnyRole('" + Roles.ADMIN + "', '" + Roles.STAFF + "')";
    public static final String INVENTORY_WRITE = "hasAnyRole('" + Roles.ADMIN + "', '" + Roles.STAFF + "')";

    private Permissions() {}
}
