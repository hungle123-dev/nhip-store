package com.fashionshop.catalog.application.port.driving;

import com.fashionshop.catalog.application.dto.CategoryNodeView;
import java.util.List;

/** The category tree as the shop shows it, open to guests (NAV-01, NAV-02, NAV-04). */
public interface CategoryMenuUseCase {

    /** The groups in display order, each with its types. */
    List<CategoryNodeView> getTree();

    /** One group or type by its path ({@code giay}, {@code giay/chay-bo}); 404 when there is none. */
    CategoryNodeView getCategory(String path);
}
