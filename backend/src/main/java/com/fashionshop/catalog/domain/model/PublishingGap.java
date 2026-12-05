package com.fashionshop.catalog.domain.model;

/** What still stops a product from going on sale (CAT-20). Sent to the admin by name. */
enum PublishingGap {
    /** The product page shows a description (PDP-01). */
    NO_DESCRIPTION,
    NO_COLOURWAY,
    /** A colourway nobody can buy: it has no size. */
    NO_SIZE,
    /** Fewer than ⚙3 photos in a colourway (BR-63, Q-S1). */
    NOT_ENOUGH_IMAGES
}
