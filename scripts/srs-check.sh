#!/usr/bin/env sh
# Checks docs/product/srs.md and docs/product/srs-learning.md against each other and the test sources
# (docs/product/srs.md section 9.3):
#   1. every test class named in either file still exists;
#   2. every requirement marked done (✅) names at least one test;
#   3. every live requirement has a learning card, and every card belongs to a live requirement.
# It catches forgotten updates, not wrong tests.
set -eu

srs="docs/product/srs.md"
cards="docs/product/srs-learning.md"
tests="backend/src/test/java"
status=0

for cls in $(grep -ohE '`[A-Z][A-Za-z0-9]*(Test|IT)(#[A-Za-z0-9_]+)?`' "$srs" "$cards" | tr -d '`' | cut -d'#' -f1 | sort -u); do
  if [ -z "$(find "$tests" -name "$cls.java" -print -quit)" ]; then
    echo "srs-check: $cls is named in the SRS docs but no $cls.java exists"
    status=1
  fi
done

grep -E '^\| [A-Z]{3}-[0-9]+ \|.*✅ \|$' "$srs" | while IFS= read -r row; do
  if ! printf '%s' "$row" | grep -qE '(Test|IT)(#[A-Za-z0-9_]+)?`'; then
    echo "srs-check: $(printf '%s' "$row" | cut -d'|' -f2 | tr -d ' ') is marked done but names no test"
    exit 1
  fi
done || status=1

# Struck-out requirements are written "| ~~CAT-23~~ |", so they never match and need no card.
live=$(grep -oE '^\| [A-Z]{3}-[0-9]+ \|' "$srs" | tr -d '| ' | sort -u)
carded=$(grep -oE '^### [A-Z]{3}-[0-9]+ ' "$cards" | cut -d' ' -f2 | sort -u)
for id in $live; do
  printf '%s\n' "$carded" | grep -qx "$id" || { echo "srs-check: $id has no learning card in $cards"; status=1; }
done
for id in $carded; do
  printf '%s\n' "$live" | grep -qx "$id" || { echo "srs-check: $cards has a card for $id, which is not a live requirement"; status=1; }
done

[ "$status" -eq 0 ] && echo "srs-check: ok"
exit "$status"
