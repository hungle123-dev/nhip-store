package com.fashionshop.catalog.application.port.driving;

import com.fashionshop.catalog.application.dto.ProductView;
import com.fashionshop.catalog.application.dto.PublishProductCommand;
import com.fashionshop.shared.application.UseCase;

/** CAT-19, CAT-20, CAT-22: put a draft or archived product on sale once nothing is missing. */
public interface PublishProductUseCase extends UseCase<PublishProductCommand, ProductView> {}
