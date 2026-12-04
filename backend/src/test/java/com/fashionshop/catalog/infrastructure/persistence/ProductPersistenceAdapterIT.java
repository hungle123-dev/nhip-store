package com.fashionshop.catalog.infrastructure.persistence;

import static com.fashionshop.catalog.domain.CatalogFixtures.POLICY;
import static com.fashionshop.catalog.domain.CatalogFixtures.details;
import static com.fashionshop.catalog.domain.CatalogFixtures.size;
import static com.fashionshop.catalog.domain.CatalogFixtures.skuId;
import static com.fashionshop.catalog.domain.CatalogFixtures.variantId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fashionshop.IntegrationTest;
import com.fashionshop.catalog.application.port.driven.ProductRepositoryPort;
import com.fashionshop.catalog.domain.exception.CatalogErrorCode;
import com.fashionshop.catalog.domain.exception.IdentifierTakenException;
import com.fashionshop.catalog.domain.model.ColorFamily;
import com.fashionshop.catalog.domain.model.Product;
import com.fashionshop.catalog.domain.model.Sku;
import com.fashionshop.catalog.domain.valueobject.NewVariant;
import com.fashionshop.catalog.domain.valueobject.ProductId;
import com.fashionshop.catalog.domain.valueobject.VariantCode;
import com.fashionshop.catalog.domain.valueobject.VariantPrice;
import com.fashionshop.shared.domain.Money;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * The mapping, constraints and version against real PostgreSQL (lesson G5.03). No @Transactional on the
 * tests: each step commits like production does, and unique names keep tests independent.
 */
@IntegrationTest
class ProductPersistenceAdapterIT {

    @Autowired
    ProductRepositoryPort products;

    @Autowired
    TransactionTemplate tx;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    Clock clock;

    @Test
    void productWithColourwaysAndSizesSurvivesARoundTrip() {
        var code = uniqueCode();
        var id = saveDraftWith(code);

        var loaded = tx.execute(status -> {
            var product = products.findById(id).orElseThrow();
            return product.variant(code).skus().stream().map(Sku::code).toList();
        });

        assertThat(loaded).containsExactly(code + "-42", code + "-43");
    }

    @Test
    void changingOnlyAPriceStillBumpsTheProductVersion() {
        var code = uniqueCode();
        var id = saveDraftWith(code);
        long before = version(id);

        tx.executeWithoutResult(status -> {
            var product = products.findById(id).orElseThrow();
            product.changePrice(code, new VariantPrice(Money.of(2_900_000), Money.of(1_990_000), null, null), now());
            products.save(product);
        });

        assertThat(version(id)).isEqualTo(before + 1);
    }

    @Test
    void racingSlugIsCaughtByTheUniqueConstraint() {
        var slug = "race-" + UUID.randomUUID();
        saveDraft(slug);

        // The use case pre-check is skipped here, as when two requests pass it at the same moment.
        assertThatThrownBy(() -> saveDraft(slug))
                .isInstanceOfSatisfying(
                        IdentifierTakenException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.SLUG_TAKEN));
    }

    @Test
    void BR02_databaseRejectsASalePriceAboveTheListPrice() {
        var code = uniqueCode();
        saveDraftWith(code);

        assertThatThrownBy(
                        () -> jdbc.sql("UPDATE catalog.product_variants SET sale_price = list_price + 1 WHERE code = ?")
                                .param(code.value())
                                .update())
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ck_product_variants_sale_below_list");
    }

    @Test
    void concurrentEditsOfTheSameVersionLetOnlyOneWin() {
        var code = uniqueCode();
        var id = saveDraftWith(code);
        // Two admins load the same version; each edit is then saved in its own transaction.
        Product first = tx.execute(status -> products.findById(id).orElseThrow());
        Product second = tx.execute(status -> products.findById(id).orElseThrow());

        tx.executeWithoutResult(status -> {
            first.changeVariant(code, "Trắng ngà", ColorFamily.BEIGE, now());
            products.save(first);
        });

        assertThatThrownBy(() -> tx.executeWithoutResult(status -> {
                    second.changeVariant(code, "Trắng sữa", ColorFamily.WHITE, now());
                    products.save(second);
                }))
                .isInstanceOf(ObjectOptimisticLockingFailureException.class);
        assertThat(colorName(code)).isEqualTo("Trắng ngà");
    }

    private ProductId saveDraftWith(VariantCode code) {
        var id = saveDraft("p-" + UUID.randomUUID());
        tx.executeWithoutResult(status -> {
            var product = products.findById(id).orElseThrow();
            product.addVariant(
                    variantId(),
                    new NewVariant(code, "Trắng", ColorFamily.WHITE, VariantPrice.listOnly(Money.of(2_900_000))),
                    now());
            product.addSku(code, skuId(), size("43", 43), now());
            product.addSku(code, skuId(), size("42", 42), now());
            products.save(product);
        });
        return id;
    }

    private ProductId saveDraft(String slug) {
        var product = Product.draft(new ProductId(UUID.randomUUID()), details(slug), POLICY, now());
        tx.executeWithoutResult(status -> products.save(product));
        return product.id();
    }

    private long version(ProductId id) {
        return jdbc.sql("SELECT version FROM catalog.products WHERE id = ?")
                .param(id.value())
                .query(Long.class)
                .single();
    }

    private String colorName(VariantCode code) {
        return jdbc.sql("SELECT color_name FROM catalog.product_variants WHERE code = ?")
                .param(code.value())
                .query(String.class)
                .single();
    }

    private Instant now() {
        return clock.instant();
    }

    private static VariantCode uniqueCode() {
        return new VariantCode(
                "T" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
    }
}
