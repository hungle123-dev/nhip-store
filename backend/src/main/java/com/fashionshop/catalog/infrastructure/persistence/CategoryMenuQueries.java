package com.fashionshop.catalog.infrastructure.persistence;

import com.fashionshop.catalog.application.port.driven.CategoryMenuPort;
import com.fashionshop.catalog.domain.model.Gender;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * One query for the whole tree. "Is there at least one product on sale" is an {@code EXISTS} per gender, which
 * stops at the first match; a {@code JOIN} with {@code COUNT} would read every product only to compare the count
 * with zero (lesson G4.04 5.3).
 */
@Component
class CategoryMenuQueries implements CategoryMenuPort {

    static final String TREE = "SELECT c.id, c.parent_id, c.path, c.name, c.sort_order,"
            + onSale("MEN") + " AS men," + onSale("WOMEN") + " AS women,"
            + onSale("KIDS") + " AS kids," + onSale("UNISEX") + " AS unisex"
            + " FROM catalog.categories c ORDER BY c.sort_order, c.path";

    private final JdbcClient jdbc;

    CategoryMenuQueries(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<CategoryRow> categories() {
        return jdbc.sql(TREE).query(CategoryMenuQueries::row).list();
    }

    private static String onSale(String gender) {
        return " EXISTS (SELECT 1 FROM catalog.products p WHERE p.category_id = c.id AND p.status = 'ACTIVE'"
                + " AND p.gender = '" + gender + "')";
    }

    private static CategoryRow row(ResultSet rs, int row) throws SQLException {
        var onSaleFor = EnumSet.noneOf(Gender.class);
        for (var gender : Gender.values()) {
            if (rs.getBoolean(gender.name().toLowerCase(Locale.ROOT))) {
                onSaleFor.add(gender);
            }
        }
        return new CategoryRow(
                rs.getObject("id", UUID.class),
                rs.getObject("parent_id", UUID.class),
                rs.getString("path"),
                rs.getString("name"),
                rs.getInt("sort_order"),
                onSaleFor);
    }
}
