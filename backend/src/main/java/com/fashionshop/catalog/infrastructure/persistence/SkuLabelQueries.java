package com.fashionshop.catalog.infrastructure.persistence;

import com.fashionshop.catalog.SkuLabel;
import com.fashionshop.catalog.application.port.driven.SkuLabelPort;
import com.fashionshop.shared.domain.SkuId;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** One join for a whole page of sizes (INV-10), so a list of 24 rows costs one query, not 24. */
@Component
class SkuLabelQueries implements SkuLabelPort {

    private final JdbcClient jdbc;

    SkuLabelQueries(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Map<SkuId, SkuLabel> describe(Collection<SkuId> skus) {
        var ids = skus.stream().map(SkuId::value).toArray(UUID[]::new);
        return jdbc
                .sql("SELECT s.id, s.code, p.name, v.color_name, s.size_label FROM catalog.skus s"
                        + " JOIN catalog.product_variants v ON v.id = s.variant_id"
                        + " JOIN catalog.products p ON p.id = v.product_id"
                        + " WHERE s.id = ANY(?)")
                .param(ids)
                .query((rs, row) -> new SkuLabel(
                        new SkuId(rs.getObject("id", UUID.class)),
                        rs.getString("code"),
                        rs.getString("name"),
                        rs.getString("color_name"),
                        rs.getString("size_label")))
                .list()
                .stream()
                .collect(Collectors.toUnmodifiableMap(SkuLabel::id, Function.identity()));
    }
}
