# Demo data (PRD appendix F)

Loaded by Flyway only when `classpath:db/seed` is in `spring.flyway.locations`, that is in the `local`
profile (and later `staging`). Production never sees these files.

Rules:
- Repeatable migrations named `R__seed_<nn>_<what>.sql`, for example `R__seed_10_catalog.sql`.
  Flyway runs them after all versioned migrations, in name order, and again whenever the file changes.
- Idempotent: insert with fixed IDs and `ON CONFLICT DO NOTHING` (or `DO UPDATE`), never plain `INSERT`.
- Fixed UUIDs make links and screenshots stable between machines.
- No real people, brands or passwords that work anywhere else.
