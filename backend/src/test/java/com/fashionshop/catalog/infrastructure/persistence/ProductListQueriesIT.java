package com.fashionshop.catalog.infrastructure.persistence;

import static com.fashionshop.catalog.domain.CatalogFixtures.POLICY;
import static com.fashionshop.catalog.domain.CatalogFixtures.black;
import static com.fashionshop.catalog.domain.CatalogFixtures.details;
import static com.fashionshop.catalog.domain.CatalogFixtures.size;
import static com.fashionshop.catalog.domain.CatalogFixtures.skuId;
import static com.fashionshop.catalog.domain.CatalogFixtures.variantId;
import static com.fashionshop.catalog.domain.CatalogFixtures.white;
import static org.assertj.core.api.Assertions.assertThat;

import com.fashionshop.IntegrationTest;
import com.fashionshop.catalog.application.dto.ProductSummaryView;
import com.fashionshop.catalog.application.port.driven.ProductListPort;
import com.fashionshop.catalog.application.port.driven.ProductListPort.Criteria;
import com.fashionshop.catalog.application.port.driven.ProductRepositoryPort;
import com.fashionshop.catalog.domain.model.Product;
import com.fashionshop.catalog.domain.model.ProductStatus;
import com.fashionshop.catalog.domain.valueobject.ProductId;
import com.fashionshop.catalog.domain.valueobject.VariantCode;
import com.fashionshop.shared.application.Page;
import com.fashionshop.shared.application.PageRequest;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * CAT-24, CAT-28, CAT-29 against real PostgreSQL: unaccent, LIKE escaping and ORDER BY are the database's
 * job, so only the database can prove them. Other tests share the tables, so every test names its products
 * with its own random token and searches for it.
 */
@IntegrationTest
class ProductListQueriesIT {

    private static final Instant T0 = Instant.parse("2026-12-05T01:00:00Z");

    @Autowired
    ProductListPort productList;

    @Autowired
    ProductRepositoryPort products;

    @Autowired
    TransactionTemplate tx;

    @Autowired
    JdbcClient jdbc;

    private final String token = "t" + UUID.randomUUID().toString().substring(0, 8);

    @Test
    void CAT29_searchIgnoresCaseAndVietnameseAccents() {
        var shoe = save("Giày Tốc Độ " + token, "toc-do-" + token, T0);
        var shirt = save("Áo Thun " + token, "ao-thun-" + token, T0);

        assertThat(names(search("GIAY TOC DO " + token))).containsExactly("Giày Tốc Độ " + token);
        assertThat(ids(search("ao thun " + token))).containsExactly(shirt.value());
        assertThat(ids(search("giày tốc độ " + token))).containsExactly(shoe.value());
    }

    @Test
    void CAT29_searchAlsoMatchesTheSlug() {
        var cap = save("Mũ lưỡi trai " + token, "slug-only-" + token, T0);

        assertThat(ids(search("slug-only-" + token))).containsExactly(cap.value());
    }

    @Test
    void CAT29_percentAndUnderscoreInTheSearchArePlainText() {
        var fifty = save("Giảm 50% " + token, "giam-50-" + token, T0);
        save("Giảm 500 " + token, "giam-500-" + token, T0);
        var underscore = save("Mã A_B " + token, "ma-a-b-" + token, T0);
        save("Mã AXB " + token, "ma-axb-" + token, T0);

        assertThat(ids(search("50% " + token))).containsExactly(fifty.value());
        assertThat(ids(search("a_b " + token))).containsExactly(underscore.value());
    }

    @Test
    void CAT28_keepsOnlyTheRequestedStatuses() {
        var draft = save("Nháp " + token, "draft-" + token, T0);
        var active = save("Đang bán " + token, "active-" + token, T0.plusSeconds(1));
        var archived = save("Ngừng bán " + token, "archived-" + token, T0.plusSeconds(2));
        setStatus(active, ProductStatus.ACTIVE); // publishing arrives in slice 2b-4
        setStatus(archived, ProductStatus.ARCHIVED);

        var onSale = productList.list(new Criteria(Set.of(ProductStatus.ACTIVE), token, new PageRequest(1, 24)));
        var notDraft = productList.list(
                new Criteria(Set.of(ProductStatus.ACTIVE, ProductStatus.ARCHIVED), token, new PageRequest(1, 24)));
        var any = productList.list(new Criteria(Set.of(), token, new PageRequest(1, 24)));

        assertThat(ids(onSale)).containsExactly(active.value());
        assertThat(ids(notDraft)).containsExactly(archived.value(), active.value());
        assertThat(ids(any)).containsExactly(archived.value(), active.value(), draft.value());
    }

    /** Three products share one timestamp: without the ID as tie-breaker, OFFSET could repeat or skip them. */
    @Test
    void CAT24_pagesNeverRepeatOrSkipRowsEvenWhenTimesTie() {
        var saved = new ArrayList<Saved>();
        for (int i = 0; i < 5; i++) {
            var at = i < 3 ? T0 : T0.plusSeconds(i);
            saved.add(new Saved(save("Trang " + i + " " + token, "page-" + i + "-" + token, at), at));
        }
        // PostgreSQL orders UUIDs byte by byte, which is the order of their text form.
        var expected = saved.stream()
                .sorted(Comparator.comparing(Saved::at)
                        .thenComparing(s -> s.id().value().toString())
                        .reversed())
                .map(s -> s.id().value())
                .toList();

        var seen = new ArrayList<UUID>();
        for (int page = 1; page <= 3; page++) {
            var result = productList.list(new Criteria(Set.of(), token, new PageRequest(page, 2)));
            assertThat(result.totalItems()).isEqualTo(5);
            seen.addAll(ids(result));
        }

        assertThat(seen).containsExactlyElementsOf(expected);
    }

    @Test
    void CAT24_eachRowCountsItsColourwaysAndSizes() {
        var id = save("Đếm " + token, "count-" + token, T0);
        var whiteCode = new VariantCode(token.toUpperCase(Locale.ROOT) + "-WHT");
        var blackCode = new VariantCode(token.toUpperCase(Locale.ROOT) + "-BLK");
        tx.executeWithoutResult(status -> {
            var product = products.findById(id).orElseThrow();
            product.addVariant(variantId(), white(whiteCode.value()), T0);
            product.addVariant(variantId(), black(blackCode.value()), T0);
            product.addSku(whiteCode, skuId(), size("42", 42), T0);
            product.addSku(whiteCode, skuId(), size("43", 43), T0);
            product.addSku(blackCode, skuId(), size("42", 42), T0);
            products.save(product);
        });

        var row = search("Đếm " + token).items().getFirst();

        assertThat(row.colourwayCount()).isEqualTo(2);
        assertThat(row.sizeCount()).isEqualTo(3);
        assertThat(row.version()).isEqualTo(1);
        assertThat(row.category().path()).isEqualTo("giay/chay-bo");
    }

    @Test
    void CAT24_anEmptyResultStillReportsItsPage() {
        var result = search("nothing-" + token);

        assertThat(result.items()).isEmpty();
        assertThat(result.totalItems()).isZero();
        assertThat(result.number()).isEqualTo(1);
    }

    private ProductId save(String name, String slug, Instant at) {
        var product = Product.draft(new ProductId(UUID.randomUUID()), details(slug, name), POLICY, at);
        tx.executeWithoutResult(status -> products.save(product));
        return product.id();
    }

    private void setStatus(ProductId id, ProductStatus status) {
        // A product that left DRAFT has a first publishing time (ck_products_first_published_at).
        var firstPublishedAt = status == ProductStatus.DRAFT ? null : OffsetDateTime.parse("2026-12-01T00:00Z");
        jdbc.sql("UPDATE catalog.products SET status = ?, first_published_at = ? WHERE id = ?")
                .params(status.name(), firstPublishedAt, id.value())
                .update();
    }

    private Page<ProductSummaryView> search(String text) {
        return productList.list(new Criteria(Set.of(), text, new PageRequest(1, 24)));
    }

    private static List<UUID> ids(Page<ProductSummaryView> page) {
        return page.items().stream().map(ProductSummaryView::id).toList();
    }

    private static List<String> names(Page<ProductSummaryView> page) {
        return page.items().stream().map(ProductSummaryView::name).toList();
    }

    private record Saved(ProductId id, Instant at) {}
}
