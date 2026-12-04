package com.fashionshop.catalog.application.port.driving;

import com.fashionshop.catalog.application.dto.ChangeVariantPriceCommand;
import com.fashionshop.catalog.application.dto.ProductView;
import com.fashionshop.shared.application.UseCase;

/** US-22: change the list or sale price of a colourway (BR-02). */
public interface ChangeVariantPriceUseCase extends UseCase<ChangeVariantPriceCommand, ProductView> {}
