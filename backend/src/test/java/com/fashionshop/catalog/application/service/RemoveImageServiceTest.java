package com.fashionshop.catalog.application.service;

import static com.fashionshop.catalog.domain.CatalogFixtures.NOW;
import static com.fashionshop.catalog.domain.CatalogFixtures.POLICY;
import static com.fashionshop.catalog.domain.CatalogFixtures.draft;
import static com.fashionshop.catalog.domain.CatalogFixtures.variantId;
import static com.fashionshop.catalog.domain.CatalogFixtures.white;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

import com.fashionshop.catalog.application.dto.RemoveImageCommand;
import com.fashionshop.catalog.application.event.ImageRemoved;
import com.fashionshop.catalog.domain.exception.CatalogErrorCode;
import com.fashionshop.catalog.domain.exception.CatalogRuleViolationException;
import com.fashionshop.catalog.domain.model.Product;
import com.fashionshop.catalog.domain.model.ProductStatus;
import com.fashionshop.catalog.domain.valueobject.ImageId;
import com.fashionshop.catalog.domain.valueobject.ImageType;
import com.fashionshop.catalog.domain.valueobject.NewImage;
import com.fashionshop.catalog.domain.valueobject.VariantCode;
import com.fashionshop.shared.domain.StaleVersionException;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class RemoveImageServiceTest {

    private static final VariantCode WHITE = new VariantCode("NR-WHT");

    private final Ports ports = new Ports();
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final RemoveImageService service = new RemoveImageService(ports.editor, events, ports.clock);

    /** The file is left to the listener: deleting it here would happen before the commit is known. */
    @Test
    void IMG08_removesTheImageAndAnnouncesItsFileWithoutDeletingIt() {
        var product = ports.stored(withImages(3));
        var image = product.variant(WHITE).images().get(1);

        var view = service.execute(command(product, image.id().value(), product.version()));

        assertThat(view.variants().getFirst().images()).hasSize(2);
        then(ports.products).should().save(product);
        then(events).should().publishEvent(new ImageRemoved(image.storageKey()));
        then(ports.images).should(never()).delete(any());
    }

    @Test
    void IMG08_aRefusedRemovalAnnouncesNothing() {
        var product = ports.stored(onSale(withImages(3)));
        var image = product.variant(WHITE).images().getFirst();

        assertThatThrownBy(() -> service.execute(command(product, image.id().value(), product.version())))
                .isInstanceOfSatisfying(
                        CatalogRuleViolationException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.NOT_ENOUGH_IMAGES));
        then(events).should(never()).publishEvent(any());
        then(ports.products).should(never()).save(any());
    }

    @Test
    void IMG10_anOutdatedVersionChangesNothing() {
        var product = ports.stored(withImages(3));
        var image = product.variant(WHITE).images().getFirst();

        assertThatThrownBy(() -> service.execute(command(product, image.id().value(), product.version() + 1)))
                .isInstanceOf(StaleVersionException.class);
        assertThat(product.variant(WHITE).images()).hasSize(3);
        then(events).should(never()).publishEvent(any());
    }

    private static RemoveImageCommand command(Product product, UUID imageId, long version) {
        return new RemoveImageCommand(product.id().value(), version, WHITE.value(), imageId);
    }

    private static Product withImages(int count) {
        var product = draft();
        product.addVariant(variantId(), white(WHITE.value()), NOW);
        for (int i = 0; i < count; i++) {
            var id = new ImageId(UUID.randomUUID());
            product.addImage(
                    WHITE, new NewImage(id, ImageType.PNG, "products/" + id.value() + ".png", null), POLICY, NOW);
        }
        return product;
    }

    /** As stored once published; publishing arrives in slice 2b-4. */
    private static Product onSale(Product draft) {
        return Product.restore(
                draft.id(),
                draft.details(),
                ProductStatus.ACTIVE,
                draft.createdAt(),
                draft.updatedAt(),
                draft.version(),
                draft.variants());
    }
}
