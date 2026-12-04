package com.fashionshop.catalog.application.port.driving;

import com.fashionshop.catalog.application.dto.ProductView;
import com.fashionshop.catalog.application.dto.UpdateProductDetailsCommand;
import com.fashionshop.shared.application.UseCase;

/** US-22: change name, texts, category or limits of a product. */
public interface UpdateProductDetailsUseCase extends UseCase<UpdateProductDetailsCommand, ProductView> {}
