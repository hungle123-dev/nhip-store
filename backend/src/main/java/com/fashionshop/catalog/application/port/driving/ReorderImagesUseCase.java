package com.fashionshop.catalog.application.port.driving;

import com.fashionshop.catalog.application.dto.ProductView;
import com.fashionshop.catalog.application.dto.ReorderImagesCommand;
import com.fashionshop.shared.application.UseCase;

/** IMG-06: put a colourway's images in a new order; the first becomes the main image (IMG-07). */
public interface ReorderImagesUseCase extends UseCase<ReorderImagesCommand, ProductView> {}
