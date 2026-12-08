package com.fashionshop.catalog.domain.model;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Who a product is made for: an attribute of the product, not a branch of the category tree (ADR-0008). */
public enum Gender {
    MEN,
    WOMEN,
    KIDS,
    UNISEX;

    /** The menus of the shop, in their order: there is no "unisex" menu (ADR-0008). */
    public static final List<Gender> MENUS = List.of(MEN, WOMEN, KIDS);

    /** NAV-02: the menus a product made for this gender is listed under. Unisex goes under men and women. */
    public Set<Gender> menus() {
        return switch (this) {
            case UNISEX -> EnumSet.of(MEN, WOMEN);
            default -> EnumSet.of(this);
        };
    }
}
