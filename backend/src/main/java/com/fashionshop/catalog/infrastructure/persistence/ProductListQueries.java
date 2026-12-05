package com.fashionshop.catalog.infrastructure.persistence;

import com.fashionshop.catalog.application.dto.ProductSummaryView;
import com.fashionshop.catalog.application.dto.ProductView.CategoryView;
import com.fashionshop.catalog.application.port.driven.ProductListPort;
import com.fashionshop.catalog.domain.model.ProductStatus;
import com.fashionshop.shared.application.Page;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * The back-office product list (CAT-24, CAT-28, CAT-29) in plain SQL, two statements per page: the total,
 * then the page's rows. JPA would load every product with its colourways only to count them (N+1, lesson
 * G4.04 10.2).
 *
 * <p>The SQL below is fixed; only parameter values change. A filter that is not asked for switches itself off
 * inside the SQL ({@code :anyStatus OR …}, {@code :text IS NULL OR …}) instead of Java gluing pieces of SQL
 * together.
 */
@Component
class ProductListQueries implements ProductListPort {

    /**
     * Shared by both statements.
     *
     * <ul>
     *   <li>{@code IN ()} with an empty list is a syntax error, so with no status filter {@link #list} sends a
     *       placeholder list and {@code :anyStatus = true} makes it irrelevant.
     *   <li>{@code CAST(:text AS text)}: PostgreSQL cannot infer the type of a bare {@code NULL} parameter.
     *   <li>{@code catalog.search_fold} lowers case and removes accents on both sides, so "Giày" and "giay"
     *       meet (migration V202612051001). Slugs are already lower case without accents.
     *   <li>{@code ESCAPE '\'}: {@link #escapeLike} turned the admin's {@code %} and {@code _} into plain
     *       characters.
     * </ul>
     */
    private static final String FILTER = """
            WHERE (:anyStatus OR p.status IN (:statuses))
              AND (CAST(:text AS text) IS NULL
                   OR catalog.search_fold(p.name) LIKE '%' || catalog.search_fold(:text) || '%' ESCAPE '\\'
                   OR p.slug LIKE '%' || catalog.search_fold(:text) || '%' ESCAPE '\\')
            """;

    private static final String COUNT = "SELECT count(*) FROM catalog.products p\n" + FILTER;

    /**
     * Picks the page's 24 IDs first, then counts colourways and sizes for those only. With the counts in the
     * SELECT of a plain OFFSET query, PostgreSQL runs them for every skipped row too: on 5,000 products, page
     * 201 took about 200 ms that way and 2 ms this way (CAT-24 learning card). The outer ORDER BY is needed
     * again because a join does not keep the CTE's order.
     */
    private static final String ROWS = """
            WITH page AS (
                SELECT p.id
                  FROM catalog.products p
                """ + FILTER + """
                 ORDER BY p.updated_at DESC, p.id DESC
                 LIMIT :limit OFFSET :offset
            )
            SELECT p.id, p.slug, p.name, p.status, c.path AS category_path, c.name AS category_name,
                   (SELECT count(*)
                      FROM catalog.product_variants v
                     WHERE v.product_id = p.id) AS colourways,
                   (SELECT count(*)
                      FROM catalog.skus s
                      JOIN catalog.product_variants v ON v.id = s.variant_id
                     WHERE v.product_id = p.id) AS sizes,
                   p.updated_at, p.version
              FROM page
              JOIN catalog.products p ON p.id = page.id
              JOIN catalog.categories c ON c.id = p.category_id
             ORDER BY p.updated_at DESC, p.id DESC
            """;

    /** Sent when no status is asked for; never compared, because {@code :anyStatus} is then true. */
    private static final List<String> NO_STATUS = List.of("-");

    private final JdbcClient jdbc;

    ProductListQueries(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Page<ProductSummaryView> list(Criteria criteria) {
        var text = criteria.text();
        var params = new HashMap<String, Object>();
        params.put("anyStatus", criteria.statuses().isEmpty());
        params.put(
                "statuses",
                criteria.statuses().isEmpty()
                        ? NO_STATUS
                        : criteria.statuses().stream().map(ProductStatus::name).toList());
        params.put("text", text == null ? null : escapeLike(text));

        long total = jdbc.sql(COUNT).params(params).query(Long.class).single();
        if (total == 0) {
            return new Page<>(List.of(), criteria.page(), criteria.size(), 0);
        }
        var rows = jdbc.sql(ROWS)
                .params(params)
                .param("limit", criteria.size())
                .param("offset", criteria.offset())
                .query(ProductListQueries::row)
                .list();
        return new Page<>(rows, criteria.page(), criteria.size(), total);
    }

    /** What the admin typed is text, not a pattern: "50%" must not mean "50 then anything" (CAT-29). */
    static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static ProductSummaryView row(ResultSet rs, int rowNum) throws SQLException {
        return new ProductSummaryView(
                rs.getObject("id", UUID.class),
                rs.getString("slug"),
                rs.getString("name"),
                rs.getString("status"),
                new CategoryView(rs.getString("category_path"), rs.getString("category_name")),
                rs.getInt("colourways"),
                rs.getInt("sizes"),
                rs.getObject("updated_at", OffsetDateTime.class).toInstant(),
                rs.getLong("version"));
    }
}
