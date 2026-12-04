package com.fashionshop.catalog.application.port.driving;

import com.fashionshop.catalog.application.dto.CreateProductCommand;
import com.fashionshop.catalog.application.dto.ProductView;
import com.fashionshop.shared.application.UseCase;

/** US-22: create a product as a draft. */
public interface CreateProductUseCase extends UseCase<CreateProductCommand, ProductView> {}
