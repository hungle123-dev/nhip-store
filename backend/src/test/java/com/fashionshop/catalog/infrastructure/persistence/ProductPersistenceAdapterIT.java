package com.fashionshop.catalog.infrastructure.persistence;

import static com.fashionshop.catalog.domain.CatalogFixtures.POLICY;
import static com.fashionshop.catalog.domain.CatalogFixtures.details;
import static com.fashionshop.catalog.domain.CatalogFixtures.size;
import static com.fashionshop.catalog.domain.CatalogFixtures.skuId;
import static com.fashionshop.catalog.domain.CatalogFixtures.variantId;
import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fashionshop.IntegrationTest;
import com.fashionshop.catalog.application.port.driven.ProductRepositoryPort;
import com.fashionshop.catalog.domain.exception.CatalogErrorCode;
import com.fashionshop.catalog.domain.exception.CatalogException;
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
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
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
                        CatalogException.class, e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.SLUG_TAKEN));
    }

    /**
     * Two admins add the same size at the same moment. Both pass the domain check and the version check, then the
     * database refuses the second insert; it must come back as a 409, not a 500. The SKU code is unique too, and
     * PostgreSQL may report that constraint first.
     */
    @Test
    void racingSizeIsCaughtByTheUniqueConstraint() throws Exception {
        var code = uniqueCode();
        var id = saveDraftWith(code);
        var firstFlushed = new CountDownLatch(1);
        var releaseFirst = new CountDownLatch(1);

        try (var pool = Executors.newFixedThreadPool(2)) {
            var first = pool.submit(() -> tx.executeWithoutResult(status -> {
                addSize(id, code, "44");
                firstFlushed.countDown();
                awaitQuietly(releaseFirst);
            }));
            assertThat(firstFlushed.await(10, SECONDS)).isTrue();
            var second = pool.submit(() -> tx.executeWithoutResult(status -> addSize(id, code, "44")));
            awaitAnInsertWaitingOnALock();
            releaseFirst.countDown();
            first.get(10, SECONDS);

            assertThatThrownBy(() -> second.get(10, SECONDS))
                    .cause()
                    .isInstanceOfSatisfying(
                            CatalogException.class,
                            e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.DUPLICATE_SIZE));
        }
    }

    /**
     * A unique constraint the adapter does not translate turns a race into a 500, as ux_skus_code did. Left out:
     * values no admin types (category paths come from migrations, storage keys are generated UUIDs), and deferred
     * constraints, checked at commit after the version check has already stopped a concurrent edit.
     */
    @Test
    void everyUniqueValueAnAdminTypesHasATranslation() {
        var notTypedByAdmins = Set.of("ux_categories_path", "ux_product_images_storage_key");
        var constraints = jdbc.sql("""
                        SELECT c.conname FROM pg_constraint c JOIN pg_namespace n ON n.oid = c.connamespace
                        WHERE n.nspname = 'catalog' AND c.contype = 'u' AND NOT c.condeferred
                        """).query(String.class).list();

        assertThat(constraints).isNotEmpty();
        assertThat(ProductPersistenceAdapter.TAKEN.keySet())
                .containsAll(constraints.stream()
                        .filter(name -> !notTypedByAdmins.contains(name))
                        .toList());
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

    /** GEN-08, BR-62: 23:30 UTC is already 06:30 the next day in Vietnam, and the stored instant must not move. */
    @Test
    void BR62_timesAreStoredAsInstantsWhateverTheSessionTimeZone() {
        var lateEvening = Instant.parse("2026-12-04T23:30:00Z");
        var product =
                Product.draft(new ProductId(UUID.randomUUID()), details("t-" + UUID.randomUUID()), POLICY, lateEvening);
        tx.executeWithoutResult(status -> products.save(product));

        var readInVietnam = tx.execute(status -> {
            jdbc.sql("SET LOCAL TIME ZONE 'Asia/Ho_Chi_Minh'").update();
            return products.findById(product.id()).orElseThrow().createdAt();
        });
        var storedUtcReading = jdbc.sql(
                        "SELECT to_char(created_at AT TIME ZONE 'UTC', 'YYYY-MM-DD HH24:MI') FROM catalog.products WHERE id = ?")
                .param(product.id().value())
                .query(String.class)
                .single();

        assertThat(readInVietnam).isEqualTo(lateEvening);
        assertThat(storedUtcReading).isEqualTo("2026-12-04 23:30");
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

    private void addSize(ProductId id, VariantCode code, String label) {
        var product = products.findById(id).orElseThrow();
        product.addSku(code, skuId(), size(label, Integer.parseInt(label)), now());
        products.save(product);
    }

    /** Waits until the second transaction's insert is blocked behind the first one's uncommitted row. */
    private void awaitAnInsertWaitingOnALock() {
        var deadline = System.nanoTime() + SECONDS.toNanos(10);
        while (System.nanoTime() < deadline) {
            var waiting = jdbc.sql("SELECT count(*) FROM pg_stat_activity WHERE wait_event_type = 'Lock'"
                            + " AND datname = current_database()")
                    .query(Long.class)
                    .single();
            if (waiting > 0) {
                return;
            }
            Thread.onSpinWait();
        }
        throw new AssertionError("the second insert never waited on the first transaction");
    }

    private static void awaitQuietly(CountDownLatch latch) {
        try {
            if (!latch.await(10, SECONDS)) {
                throw new AssertionError("the test never released the first transaction");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError(e);
        }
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
