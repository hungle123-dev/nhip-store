package com.fashionshop.catalog.application.port.driving;

import com.fashionshop.catalog.application.dto.AddImageCommand;
import com.fashionshop.catalog.application.dto.ProductView;
import com.fashionshop.shared.application.UseCase;

/** IMG-01: add a photo at the end of a colourway's images. */
public interface AddImageUseCase extends UseCase<AddImageCommand, ProductView> {}
