package com.fashionshop.catalog.application.service;

import static com.fashionshop.catalog.domain.CatalogFixtures.NOW;
import static com.fashionshop.catalog.domain.CatalogFixtures.as;
import static com.fashionshop.catalog.domain.CatalogFixtures.publishableDraft;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import com.fashionshop.catalog.application.dto.ArchiveProductCommand;
import com.fashionshop.catalog.domain.model.Product;
import com.fashionshop.catalog.domain.model.ProductStatus;
import com.fashionshop.shared.domain.StaleVersionException;
import org.junit.jupiter.api.Test;

class ArchiveProductServiceTest {

    private final Ports ports = new Ports();
    private final ArchiveProductService service = new ArchiveProductService(ports.editor, ports.clock);

    @Test
    void CAT21_archivesAndSaves() {
        var product = ports.stored(as(publishableDraft(), ProductStatus.ACTIVE, NOW));

        var view = service.execute(command(product, product.version()));

        assertThat(view.status()).isEqualTo("ARCHIVED");
        assertThat(view.firstPublishedAt()).isEqualTo(NOW);
        then(ports.products).should().save(product);
    }

    @Test
    void CAT21_anOutdatedVersionArchivesNothing() {
        var product = ports.stored(as(publishableDraft(), ProductStatus.ACTIVE, NOW));

        assertThatThrownBy(() -> service.execute(command(product, product.version() + 1)))
                .isInstanceOf(StaleVersionException.class);
        assertThat(product.status()).isEqualTo(ProductStatus.ACTIVE);
        then(ports.products).should(never()).save(any());
    }

    private static ArchiveProductCommand command(Product product, long version) {
        return new ArchiveProductCommand(product.id().value(), version);
    }
}
