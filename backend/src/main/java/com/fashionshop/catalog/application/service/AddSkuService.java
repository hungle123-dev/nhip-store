package com.fashionshop.catalog.application.service;

import com.fashionshop.catalog.application.dto.AddSkuCommand;
import com.fashionshop.catalog.application.dto.ProductView;
import com.fashionshop.catalog.application.port.driven.ProductRepositoryPort;
import com.fashionshop.catalog.application.port.driving.AddSkuUseCase;
import com.fashionshop.catalog.domain.exception.CatalogErrorCode;
import com.fashionshop.catalog.domain.exception.IdentifierTakenException;
import com.fashionshop.catalog.domain.valueobject.SizeLabel;
import com.fashionshop.catalog.domain.valueobject.SkuSpec;
import com.fashionshop.shared.domain.SkuId;
import com.fashionshop.shared.domain.UuidV7;
import com.fashionshop.shared.security.Permissions;
import java.time.Clock;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** US-22: add a size to a colourway. Its stock record is created by inventory in slice 3. */
@Service
@Transactional
@PreAuthorize(Permissions.CATALOG_WRITE)
class AddSkuService implements AddSkuUseCase {

    private final ProductEditor editor;
    private final ProductRepositoryPort products;
    private final Clock clock;

    AddSkuService(ProductEditor editor, ProductRepositoryPort products, Clock clock) {
        this.editor = editor;
        this.products = products;
        this.clock = clock;
    }

    @Override
    public ProductView execute(AddSkuCommand command) {
        var code = ProductEditor.existingVariant(command.code());
        var size = new SkuSpec(new SizeLabel(command.size()), command.sizeOrder(), command.gtin());
        var gtin = size.gtin();
        if (gtin != null && products.existsByGtin(gtin)) {
            throw new IdentifierTakenException(CatalogErrorCode.GTIN_TAKEN, "Mã vạch " + gtin + " đã được dùng.", gtin);
        }
        var skuId = new SkuId(UuidV7.generate(clock));
        return editor.edit(
                command.productId(),
                command.expectedVersion(),
                product -> product.addSku(code, skuId, size, clock.instant()));
    }
}
