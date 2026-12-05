package com.fashionshop.catalog.application.service;

import static com.fashionshop.catalog.domain.CatalogFixtures.draft;
import static com.fashionshop.catalog.domain.CatalogFixtures.publishableDraft;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import com.fashionshop.catalog.application.dto.PublishProductCommand;
import com.fashionshop.catalog.domain.exception.CatalogErrorCode;
import com.fashionshop.catalog.domain.exception.CatalogRuleViolationException;
import com.fashionshop.catalog.domain.model.Product;
import com.fashionshop.shared.domain.StaleVersionException;
import org.junit.jupiter.api.Test;

class PublishProductServiceTest {

    private final Ports ports = new Ports();
    private final PublishProductService service = new PublishProductService(ports.editor, ports.clock);

    @Test
    void CAT19_publishesAtTheClocksTimeAndSaves() {
        var product = ports.stored(publishableDraft());

        var view = service.execute(command(product, product.version()));

        assertThat(view.status()).isEqualTo("ACTIVE");
        assertThat(view.firstPublishedAt()).isEqualTo(ports.clock.instant());
        then(ports.products).should().save(product);
    }

    @Test
    void CAT20_anIncompleteProductIsNotSaved() {
        var product = ports.stored(draft());

        assertThatThrownBy(() -> service.execute(command(product, product.version())))
                .isInstanceOfSatisfying(
                        CatalogRuleViolationException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.NOT_PUBLISHABLE));
        then(ports.products).should(never()).save(any());
    }

    /** The admin publishes what they checked, not what someone else changed since. */
    @Test
    void CAT19_anOutdatedVersionPublishesNothing() {
        var product = ports.stored(publishableDraft());

        assertThatThrownBy(() -> service.execute(command(product, product.version() + 1)))
                .isInstanceOf(StaleVersionException.class);
        assertThat(product.firstPublishedAt()).isEmpty();
        then(ports.products).should(never()).save(any());
    }

    private static PublishProductCommand command(Product product, long version) {
        return new PublishProductCommand(product.id().value(), version);
    }
}
