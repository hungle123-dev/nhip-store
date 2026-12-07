package com.fashionshop.catalog.infrastructure.persistence;

import com.fashionshop.catalog.SkuLabel;
import com.fashionshop.catalog.application.port.driven.SkuLabelPort;
import com.fashionshop.shared.domain.SkuId;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Labels of sizes for other modules: one join for a whole page (INV-10), so 24 rows cost one query, not 24; and
 * the sizes of a colourway on sale (INV-11).
 */
@Component
class SkuLabelQueries implements SkuLabelPort {

    private static final String LABEL = "SELECT s.id, s.code, p.name, v.color_name, s.size_label FROM catalog.skus s"
            + " JOIN catalog.product_variants v ON v.id = s.variant_id"
            + " JOIN catalog.products p ON p.id = v.product_id";

    private final JdbcClient jdbc;

    SkuLabelQueries(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Map<SkuId, SkuLabel> describe(Collection<SkuId> skus) {
        var ids = skus.stream().map(SkuId::value).toArray(UUID[]::new);
        return jdbc.sql(LABEL + " WHERE s.id = ANY(?)").param(ids).query(SkuLabelQueries::label).list().stream()
                .collect(Collectors.toUnmodifiableMap(SkuLabel::id, Function.identity()));
    }

    /** The code breaks ties in size order, so two sizes given the same order still come out the same way. */
    @Override
    public List<SkuLabel> sizesOnSale(String variantCode) {
        return jdbc.sql(LABEL + " WHERE v.code = ? AND p.status = 'ACTIVE' ORDER BY s.size_order, s.code")
                .param(variantCode)
                .query(SkuLabelQueries::label)
                .list();
    }

    private static SkuLabel label(ResultSet rs, int row) throws SQLException {
        return new SkuLabel(
                new SkuId(rs.getObject("id", UUID.class)),
                rs.getString("code"),
                rs.getString("name"),
                rs.getString("color_name"),
                rs.getString("size_label"));
    }
}
