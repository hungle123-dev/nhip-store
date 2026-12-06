package com.fashionshop.catalog.application.port.driving;

import com.fashionshop.catalog.application.dto.ArchiveProductCommand;
import com.fashionshop.catalog.application.dto.ProductView;
import com.fashionshop.shared.application.UseCase;

/** CAT-21, CAT-22: take a product on sale off sale, keeping it for orders and a later return. */
public interface ArchiveProductUseCase extends UseCase<ArchiveProductCommand, ProductView> {}
