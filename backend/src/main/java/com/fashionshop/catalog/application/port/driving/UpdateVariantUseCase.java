package com.fashionshop.catalog.application.port.driving;

import com.fashionshop.catalog.application.dto.ProductView;
import com.fashionshop.catalog.application.dto.UpdateVariantCommand;
import com.fashionshop.shared.application.UseCase;

/** US-22: rename a colourway or change its colour family. */
public interface UpdateVariantUseCase extends UseCase<UpdateVariantCommand, ProductView> {}
