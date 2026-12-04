-- Infrastructure tables shared by every module. Flyway creates the `platform` schema
-- (spring.flyway.schemas) before this script runs, and it is the default search path here.

-- Spring Modulith event publication registry (transactional outbox, ADR-0004).
-- Copied from spring-modulith-events-jdbc 2.2.0, schemas/v2/schema-postgresql.sql,
-- because schema initialization is owned by Flyway (spring.modulith.events.jdbc.schema-initialization.enabled=false).
CREATE TABLE event_publication
(
    id                     UUID                     NOT NULL,
    listener_id            TEXT                     NOT NULL,
    event_type             TEXT                     NOT NULL,
    serialized_event       TEXT                     NOT NULL,
    publication_date       TIMESTAMP WITH TIME ZONE NOT NULL,
    completion_date        TIMESTAMP WITH TIME ZONE,
    status                 TEXT,
    completion_attempts    INT,
    last_resubmission_date TIMESTAMP WITH TIME ZONE,
    PRIMARY KEY (id)
);
CREATE INDEX event_publication_serialized_event_hash_idx ON event_publication USING hash (serialized_event);
CREATE INDEX event_publication_by_completion_date_idx ON event_publication (completion_date);

-- ShedLock: one scheduled job run at a time across api and worker processes.
CREATE TABLE shedlock
(
    name       VARCHAR(64)              NOT NULL,
    lock_until TIMESTAMP WITH TIME ZONE NOT NULL,
    locked_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    locked_by  VARCHAR(255)             NOT NULL,
    PRIMARY KEY (name)
);
