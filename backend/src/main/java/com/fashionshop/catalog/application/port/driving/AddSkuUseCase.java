package com.fashionshop.catalog.application.port.driving;

import com.fashionshop.catalog.application.dto.AddSkuCommand;
import com.fashionshop.catalog.application.dto.ProductView;
import com.fashionshop.shared.application.UseCase;

/** US-22: add a size to a colourway. */
public interface AddSkuUseCase extends UseCase<AddSkuCommand, ProductView> {}
