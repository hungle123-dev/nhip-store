package com.fashionshop.catalog.application.port.driving;

import com.fashionshop.catalog.application.dto.ProductView;
import com.fashionshop.catalog.application.dto.RemoveImageCommand;
import com.fashionshop.shared.application.UseCase;

/** IMG-08: remove a photo from a colourway; a product on sale keeps at least ⚙3 per colourway. */
public interface RemoveImageUseCase extends UseCase<RemoveImageCommand, ProductView> {}
