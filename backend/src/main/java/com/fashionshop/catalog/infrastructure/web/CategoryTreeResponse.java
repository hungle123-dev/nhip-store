package com.fashionshop.catalog.infrastructure.web;

import java.util.List;

/** NAV-01: the groups of the category tree in display order, each with its types. */
record CategoryTreeResponse(List<CategoryNodeResponse> groups) {}
