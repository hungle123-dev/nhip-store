package com.fashionshop.inventory.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.fashionshop.IntegrationTest;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * The adapter's own SQL, explained by PostgreSQL. A query that cannot use its index still answers correctly, only
 * slower as the tables grow, so no other test would notice (lesson G4.05 5.4, 7.3). Seq scans are switched off
 * so the planner shows whether it can use the index at all, even on the small test tables.
 */
@IntegrationTest
class StockQueryPlansIT {

    @Autowired
    DataSource dataSource;

    @Test
    void INV09_aLedgerPageIsReadThroughItsIndex() throws Exception {
        // Constants, as the bound parameters of the real query: a volatile function such as gen_random_uuid()
        // could not be used to search the index at all.
        var query = StockReadQueries.LEDGER_AFTER
                .replace(":sku", "'0190a3c4-7b2e-7c1d-9e8f-000000000001'")
                .replace(":at", "'2026-12-07T03:00:00Z'")
                .replace(":id", "'0190a3c4-7b2e-7c1d-9e8f-000000000002'")
                .replace(":limit", "21");

        assertThat(plan(query))
                .contains("ix_stock_movements_sku_occurred")
                .contains("Index Cond: ((sku_id = ")
                .doesNotContain("Sort");
    }

    /**
     * The expression is written as in ix_stock_items_available. Spelt otherwise, the index still gives the order,
     * but the condition becomes a filter over every entry: hence the check on {@code Index Cond}, not on the name.
     */
    @Test
    void INV10_theLowStockListIsReadThroughItsExpressionIndex() throws Exception {
        var query = StockReadQueries.LOW_STOCK
                .replace(":threshold", "5")
                .replace(":size", "24")
                .replace(":offset", "0");

        assertThat(plan(query))
                .contains("ix_stock_items_available")
                .contains("Index Cond: ((on_hand - reserved) <= 5)")
                .doesNotContain("Sort");
    }

    private String plan(String query) throws Exception {
        try (var connection = dataSource.getConnection();
                var statement = connection.createStatement()) {
            statement.execute("SET enable_seqscan = off");
            var plan = new StringBuilder();
            try (var rows = statement.executeQuery("EXPLAIN " + query)) {
                while (rows.next()) {
                    plan.append(rows.getString(1)).append(System.lineSeparator());
                }
            } finally {
                statement.execute("RESET enable_seqscan");
            }
            return plan.toString();
        }
    }
}
