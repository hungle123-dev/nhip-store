package com.fashionshop.catalog.application.port.driving;

import com.fashionshop.catalog.application.dto.ProductView;
import com.fashionshop.catalog.application.dto.RemoveSkuCommand;
import com.fashionshop.shared.application.UseCase;

/** US-22: remove a size added by mistake while the product is a draft. */
public interface RemoveSkuUseCase extends UseCase<RemoveSkuCommand, ProductView> {}
