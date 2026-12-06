package com.fashionshop.catalog.domain.model;

import static com.fashionshop.catalog.domain.CatalogFixtures.NOW;
import static com.fashionshop.catalog.domain.CatalogFixtures.POLICY;
import static com.fashionshop.catalog.domain.CatalogFixtures.as;
import static com.fashionshop.catalog.domain.CatalogFixtures.draft;
import static com.fashionshop.catalog.domain.CatalogFixtures.publishableDraft;
import static com.fashionshop.catalog.domain.model.ProductStatus.ACTIVE;
import static com.fashionshop.catalog.domain.model.ProductStatus.ARCHIVED;
import static com.fashionshop.catalog.domain.model.ProductStatus.DRAFT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.fashionshop.catalog.domain.exception.CatalogErrorCode;
import com.fashionshop.catalog.domain.exception.CatalogRuleViolationException;
import java.time.Duration;
import java.time.Instant;
import java.util.function.BiConsumer;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * The status table of US-22, every cell, on a product that meets CAT-20 so only the status decides (lesson
 * G5.01 5.2). Read it next to {@link StatusChange}: each row there is a group of cells here.
 */
class ProductStatusTransitionTest {

    private static final Instant LATER = NOW.plus(Duration.ofDays(1));

    enum Action {
        PUBLISH((product, now) -> product.publish(POLICY, now)),
        ARCHIVE(Product::archive);

        private final BiConsumer<Product, Instant> apply;

        Action(BiConsumer<Product, Instant> apply) {
            this.apply = apply;
        }
    }

    /** {@code to == null}: a wrong move, CAT-22. */
    static Stream<Arguments> table() {
        return Stream.of(
                arguments(DRAFT, Action.PUBLISH, ACTIVE),
                arguments(ACTIVE, Action.PUBLISH, null),
                arguments(ARCHIVED, Action.PUBLISH, ACTIVE),
                arguments(DRAFT, Action.ARCHIVE, null),
                arguments(ACTIVE, Action.ARCHIVE, ARCHIVED),
                arguments(ARCHIVED, Action.ARCHIVE, null));
    }

    @ParameterizedTest(name = "{0} + {1} -> {2}")
    @MethodSource("table")
    void CAT22_onlyTheMovesInTheTableAreAllowed(ProductStatus from, Action action, @Nullable ProductStatus to) {
        var product = as(publishableDraft(), from, from == DRAFT ? null : NOW);
        var updatedAt = product.updatedAt();

        if (to != null) {
            action.apply.accept(product, LATER);
            assertThat(product.status()).isEqualTo(to);
            assertThat(product.updatedAt()).isEqualTo(LATER);
            return;
        }
        assertThatThrownBy(() -> action.apply.accept(product, LATER))
                .isInstanceOfSatisfying(CatalogRuleViolationException.class, e -> {
                    assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.INVALID_STATUS_CHANGE);
                    assertThat(e.arguments())
                            .containsEntry("action", action.name())
                            .containsEntry("from", from.name());
                    assertThat(e).hasMessageContaining(from.name());
                });
        assertThat(product.status()).isEqualTo(from);
        assertThat(product.updatedAt()).isEqualTo(updatedAt);
    }

    /** Taking a product off sale does not make it new again when it comes back (BRW-07). */
    @Test
    void CAT21_archivingKeepsTheFirstPublishingTime() {
        var product = as(publishableDraft(), ACTIVE, NOW);

        product.archive(LATER);

        assertThat(product.status()).isEqualTo(ARCHIVED);
        assertThat(product.firstPublishedAt()).contains(NOW);
    }

    /** A wrong move is reported as such, even when the product also has gaps (CAT-22 before CAT-20). */
    @Test
    void CAT22_publishingAProductOnSaleSaysSoEvenWhenItHasGaps() {
        var incomplete = as(draft(), ACTIVE, NOW);

        assertThatThrownBy(() -> incomplete.publish(POLICY, LATER))
                .isInstanceOfSatisfying(
                        CatalogRuleViolationException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.INVALID_STATUS_CHANGE));
    }
}
