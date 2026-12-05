package com.fashionshop;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Rules every migration must follow, checked on the schema Flyway actually built. */
@IntegrationTest
class SchemaConventionsIT {

    @Autowired
    JdbcClient jdbc;

    /**
     * GEN-08, BR-62: a {@code timestamp} without a zone stores a wall-clock reading, whose meaning changes with
     * the server's time zone and nobody notices (lesson G4.01 7.2). Flyway's own history table is not ours.
     */
    @Test
    void BR62_everyTimestampColumnKeepsItsTimeZone() {
        var withoutZone = jdbc.sql("""
                        SELECT table_schema || '.' || table_name || '.' || column_name
                        FROM information_schema.columns
                        WHERE data_type = 'timestamp without time zone'
                          AND table_schema NOT IN ('pg_catalog', 'information_schema')
                          AND table_name <> 'flyway_schema_history'
                        """).query(String.class).list();

        assertThat(withoutZone).isEmpty();
    }
}
