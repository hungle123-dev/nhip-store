#!/bin/sh
# Conventional Commits with the module as scope (docs/engineering/coding-conventions.md 7).
# Used by the lefthook commit-msg hook; CI checks PR titles with the same rule (pr-title.yml).
set -eu

msg_file="$1"
first_line=$(head -n 1 "$msg_file" | tr -d '\r')

# Git-generated messages are fine as they are.
case "$first_line" in
  Merge\ *|Revert\ *|fixup!\ *|squash!\ *) exit 0 ;;
esac

types='feat|fix|refactor|perf|test|docs|build|ci|chore|revert|style'
scopes='catalog|inventory|pricing|loyalty|payment|identity|cart|drop|geo|content|ordering|search|notification|analytics|audit|shared|fe|infra|contracts|build|ci|docs|deps'
pattern="^($types)(\(($scopes)\))?!?: [^ ].{0,70}$"

if printf '%s' "$first_line" | grep -Eq "$pattern"; then
  exit 0
fi

cat >&2 <<MSG
Commit message does not follow Conventional Commits:
  $first_line

Expected: <type>(<scope>): <summary>   (summary at most ~72 characters)
  types:  ${types}
  scopes: ${scopes}
Example: feat(ordering): add COD order flow
MSG
exit 1
