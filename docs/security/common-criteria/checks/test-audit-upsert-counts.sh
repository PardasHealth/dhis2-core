#!/bin/sh
# FAU_GEN.1.1-AC-038 / AC-039. Prove counts belong to each writer across a real conflict.
set -eu
if [ "${1:-}" != "--isolated" ]; then
  exec pg_virtualenv sh "$0" --isolated
fi
work=$(mktemp -d)
psql -Xq -v ON_ERROR_STOP=1 -c 'CREATE TABLE datavalue (id integer PRIMARY KEY, value integer)'
# Synchronize after A has inserted, leaving its transaction open for the conflicting writer.
(
  cd "$work"
  psql -XqAt -v ON_ERROR_STOP=1 >a <<'SQL'
BEGIN;
INSERT INTO datavalue VALUES(1,1) ON CONFLICT(id) DO UPDATE SET value=excluded.value;
\! touch ready
SELECT pg_sleep(2);
SELECT pg_stat_get_xact_tuples_inserted('datavalue'::regclass),
       pg_stat_get_xact_tuples_updated('datavalue'::regclass);
COMMIT;
SQL
) &
writer=$!
until test -e "$work/ready"; do
  kill -0 "$writer"
  sleep .05
done
psql -XqAt -v ON_ERROR_STOP=1 >"$work/b" <<'SQL'
BEGIN;
SET LOCAL statement_timeout = '10s';
INSERT INTO datavalue VALUES(1,2),(2,3) ON CONFLICT(id) DO UPDATE SET value=excluded.value;
SELECT pg_stat_get_xact_tuples_inserted('datavalue'::regclass),
       pg_stat_get_xact_tuples_updated('datavalue'::regclass);
ROLLBACK;
SQL
wait "$writer"
grep -Fx '1|0' "$work/a"
grep -Fx '1|1' "$work/b"
test "$(psql -XqAt -c 'SELECT value FROM datavalue')" = 1
echo 'Concurrent insert, conflict update and rollback passed'
