package com.fashionshop.catalog.application.service;

import static com.fashionshop.catalog.domain.CatalogFixtures.NOW;
import static com.fashionshop.catalog.domain.CatalogFixtures.POLICY;
import static com.fashionshop.catalog.domain.CatalogFixtures.draft;
import static com.fashionshop.catalog.domain.CatalogFixtures.variantId;
import static com.fashionshop.catalog.domain.CatalogFixtures.white;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import com.fashionshop.catalog.application.dto.ProductView.ImageView;
import com.fashionshop.catalog.application.dto.ReorderImagesCommand;
import com.fashionshop.catalog.domain.exception.CatalogErrorCode;
import com.fashionshop.catalog.domain.exception.CatalogException;
import com.fashionshop.catalog.domain.model.Product;
import com.fashionshop.catalog.domain.model.ProductImage;
import com.fashionshop.catalog.domain.valueobject.ImageId;
import com.fashionshop.catalog.domain.valueobject.ImageType;
import com.fashionshop.catalog.domain.valueobject.NewImage;
import com.fashionshop.catalog.domain.valueobject.VariantCode;
import com.fashionshop.shared.domain.StaleVersionException;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ReorderImagesServiceTest {

    private static final VariantCode WHITE = new VariantCode("NR-WHT");

    private final Ports ports = new Ports();
    private final ReorderImagesService service = new ReorderImagesService(ports.editor, ports.clock);

    @Test
    void IMG07_theImageMovedFirstBecomesTheMainOneAndTheOldMainTheHover() {
        var product = ports.stored(withWhite());
        var images = product.variant(WHITE).images();

        var view = service.execute(command(product, ids(images.get(2), images.get(0), images.get(1))));

        assertThat(view.variants().getFirst().images())
                .extracting(ImageView::id, ImageView::role)
                .containsExactly(
                        tuple(images.get(2).id().value(), "MAIN"),
                        tuple(images.get(0).id().value(), "HOVER"),
                        tuple(images.get(1).id().value(), "GALLERY"));
        then(ports.products).should().save(product);
    }

    @Test
    void IMG10_anOutdatedVersionChangesNothing() {
        var product = ports.stored(withWhite());
        var images = product.variant(WHITE).images();
        var outdated = new ReorderImagesCommand(
                product.id().value(), product.version() + 1, WHITE.value(), ids(images.get(1), images.get(0)));

        assertThatThrownBy(() -> service.execute(outdated)).isInstanceOf(StaleVersionException.class);
        assertThat(product.variant(WHITE).images()).isEqualTo(images);
        then(ports.products).should(never()).save(any());
    }

    @Test
    void aColourwayCodeThatCannotExistIsNotFound() {
        var product = ports.stored(withWhite());

        assertThatThrownBy(() -> service.execute(
                        new ReorderImagesCommand(product.id().value(), product.version(), "not a code", List.of())))
                .isInstanceOfSatisfying(
                        CatalogException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.VARIANT_NOT_FOUND));
    }

    private static ReorderImagesCommand command(Product product, List<UUID> order) {
        return new ReorderImagesCommand(product.id().value(), product.version(), WHITE.value(), order);
    }

    private static List<UUID> ids(ProductImage... images) {
        return Arrays.stream(images).map(i -> i.id().value()).toList();
    }

    private static Product withWhite() {
        var product = draft();
        product.addVariant(variantId(), white(WHITE.value()), NOW);
        for (int i = 0; i < 3; i++) {
            var id = new ImageId(UUID.randomUUID());
            product.addImage(
                    WHITE, new NewImage(id, ImageType.JPEG, "products/" + id.value() + ".jpg", null), POLICY, NOW);
        }
        return product;
    }
}
