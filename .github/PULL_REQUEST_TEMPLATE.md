## Story / rule
<!-- US-xx, BR-xx, ADR-xxxx, and the SRS requirement IDs this PR completes (CAT-19, IMG-01…). One story per PR. -->

## What changed
<!-- The why first, then the what. Keep it under ~400 changed lines (generated files excluded). -->

## How to test
<!-- Commands, data, or steps a reviewer can repeat. -->

## Screenshots (frontend)

## Definition of Done (docs/engineering/coding-conventions.md 10)
- [ ] `task check` is green locally; CI is green
- [ ] Business rules have tests named after their ID (e.g. `BR21_codSkipsPendingPayment`)
- [ ] SRS requirements of this PR are ✅ with their tests in docs/product/srs.md; `task srs:check` is green
- [ ] API change: `task contracts` was run and `contracts/openapi.json` is committed
- [ ] New table or column: Flyway migration added, no edit to an applied migration
- [ ] No secret, no `System.out`, no `TODO` without a story or rule ID
- [ ] Docs updated (PRD, architecture or ADR) if behaviour or a decision changed
- [ ] I read my own diff once more before merging
