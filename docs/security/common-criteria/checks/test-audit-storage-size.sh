#!/bin/sh
# Run only inside an ephemeral cluster created by pg_virtualenv for this test.
set -eu
if [ "${1:-}" != "--isolated" ]; then
  exec pg_virtualenv sh "$0" --isolated
fi
check="$(dirname "$0")/audit-storage-size.sh"
expect() {
  status=0
  expected=$1
  shift
  sh "$check" "$@" || status=$?
  test "$status" -eq "$expected" || exit 1
}
schema="cc_fixture_$$"
expect 3 "$schema" 1
psql -Xq -v ON_ERROR_STOP=1 -v schema="$schema" <<'SQL'
CREATE SCHEMA :"schema";
CREATE TABLE :"schema".audit(id bigint PRIMARY KEY, payload text);
INSERT INTO :"schema".audit VALUES (1,'fixture');
SQL
size=$(psql -XAtq -c "SELECT pg_total_relation_size('$schema.audit')")
expect 0 "$schema" "$size"
expect 2 "$schema" "$((size-1))"
expect 0 "$schema" "$((size+1))"
expect 3 "$schema" 0
expect 3 "$schema" -1
expect 3 "$schema" 9223372036854775808
expect 3 "$schema" invalid
expect 3 "$schema"
expect 3 "$schema'" 1
test "$(psql -XAtq -c "SELECT count(*) FROM $schema.audit")" = 1
psql -Xq -v ON_ERROR_STOP=1 -c "CREATE TABLE $schema.child () INHERITS ($schema.audit)"
expect 3 "$schema" "$size"
echo "Audit size checks passed"
