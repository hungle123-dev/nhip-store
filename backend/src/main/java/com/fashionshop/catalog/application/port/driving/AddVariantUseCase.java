package com.fashionshop.catalog.application.port.driving;

import com.fashionshop.catalog.application.dto.AddVariantCommand;
import com.fashionshop.catalog.application.dto.ProductView;
import com.fashionshop.shared.application.UseCase;

/** US-22: add a colourway with its price. */
public interface AddVariantUseCase extends UseCase<AddVariantCommand, ProductView> {}
