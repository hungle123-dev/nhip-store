package com.fashionshop.catalog.application.service;

import static com.fashionshop.catalog.domain.CatalogFixtures.NOW;
import static com.fashionshop.catalog.domain.CatalogFixtures.draft;
import static com.fashionshop.catalog.domain.CatalogFixtures.variantId;
import static com.fashionshop.catalog.domain.CatalogFixtures.white;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;

import com.fashionshop.catalog.application.dto.AddImageCommand;
import com.fashionshop.catalog.domain.TestImages;
import com.fashionshop.catalog.domain.exception.CatalogErrorCode;
import com.fashionshop.catalog.domain.exception.CatalogRuleViolationException;
import com.fashionshop.catalog.domain.model.Product;
import com.fashionshop.catalog.domain.valueobject.ImageType;
import com.fashionshop.shared.domain.StaleVersionException;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AddImageServiceTest {

    private final Ports ports = new Ports();
    private final AddImageService service = new AddImageService(ports.editor, ports.images, ports.clock);

    @BeforeEach
    void keys() {
        given(ports.images.keyFor(any(), any(), any()))
                .willAnswer(call -> "products/" + call.getArgument(1) + "."
                        + call.<ImageType>getArgument(2).extension());
    }

    @Test
    void IMG01_storesTheFileThenSavesTheProductWithTheImageLast() {
        var product = ports.stored(withWhite());
        var file = new BytesImageFileInput(TestImages.webp());

        var view = service.execute(command(product, null, file));

        var order = inOrder(ports.images, ports.products);
        order.verify(ports.images).store(anyString(), eq(ImageType.WEBP), eq(file));
        order.verify(ports.products).save(product);
        assertThat(view.variants().getFirst().images()).singleElement().satisfies(image -> {
            assertThat(image.url()).startsWith("https://img.test/products/").endsWith(".webp");
            assertThat(image.alt()).isEqualTo("Giày chạy bộ Nhịp Run – Trắng");
        });
    }

    @Test
    void IMG03_aFileThatIsNotAnImageIsRefusedBeforeAnythingIsStored() {
        var product = ports.stored(withWhite());

        assertThatThrownBy(() -> service.execute(command(product, null, new BytesImageFileInput(TestImages.html()))))
                .isInstanceOfSatisfying(
                        CatalogRuleViolationException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.UNSUPPORTED_IMAGE));
        then(ports.images).should(never()).store(any(), any(), any());
        then(ports.products).should(never()).save(any());
    }

    @Test
    void IMG04_aFullColourwayStoresNothing() {
        var product = ports.stored(withWhite());
        for (int i = 0; i < 8; i++) {
            service.execute(command(product, null, new BytesImageFileInput(TestImages.png())));
        }
        clearInvocations(ports.images, ports.products);

        assertThatThrownBy(() -> service.execute(command(product, null, new BytesImageFileInput(TestImages.png()))))
                .isInstanceOfSatisfying(
                        CatalogRuleViolationException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.TOO_MANY_IMAGES));
        then(ports.images).should(never()).store(any(), any(), any());
    }

    @Test
    void IMG10_anOutdatedVersionStoresNothing() {
        var product = ports.stored(withWhite());
        var outdated = new AddImageCommand(
                product.id().value(),
                product.version() + 1,
                "NR-WHT",
                null,
                new BytesImageFileInput(TestImages.jpeg()));

        assertThatThrownBy(() -> service.execute(outdated)).isInstanceOf(StaleVersionException.class);
        then(ports.images).should(never()).store(any(), any(), any());
    }

    private static AddImageCommand command(Product product, @Nullable String alt, BytesImageFileInput file) {
        return new AddImageCommand(product.id().value(), product.version(), "NR-WHT", alt, file);
    }

    private static Product withWhite() {
        var product = draft();
        product.addVariant(variantId(), white("NR-WHT"), NOW);
        return product;
    }
}
