#!/bin/sh
# FAU_STG.3.1-AC-001 / FAU_STG.4.1-AC-001, AUD-F06. No policy default.
# Supply the schema and approved relation size in bytes. Use libpq connection settings.
set -eu
if [ "$#" -ne 2 ] || [ -z "$1" ]; then
  echo "Usage: audit-storage-size.sh SCHEMA LIMIT_BYTES" >&2
  exit 3
fi
case "$2" in
  ''|0*|*[!0-9]*) echo "LIMIT_BYTES must be a positive decimal integer" >&2; exit 3 ;;
esac
# Use an explicit schema. Reject views and partitioned parents whose size could be misleading.
if ! result=$(psql -X -qAt -v ON_ERROR_STOP=1 -v schema="$1" -v limit_bytes="$2" <<'SQL'
BEGIN READ ONLY;
WITH measurement AS MATERIALIZED (
  SELECT pg_catalog.pg_total_relation_size(c.oid) AS bytes
  FROM pg_catalog.pg_class c
  JOIN pg_catalog.pg_namespace n ON n.oid = c.relnamespace
  WHERE n.nspname = :'schema' AND c.relname = 'audit' AND c.relkind = 'r'
    AND NOT EXISTS (SELECT FROM pg_catalog.pg_inherits WHERE inhparent = c.oid)
)
SELECT CASE WHEN bytes > :'limit_bytes'::bigint THEN 'EXCEEDED' ELSE 'WITHIN' END
       || ' audit_relation_bytes=' || bytes
FROM measurement WHERE bytes IS NOT NULL;
COMMIT;
SQL
); then
  echo "UNKNOWN audit size query failed" >&2
  exit 3
fi
case "$result" in
  'WITHIN '*) echo "$result limit_bytes=$2"; exit 0 ;;
  'EXCEEDED '*) echo "$result limit_bytes=$2"; exit 2 ;;
  *) echo "UNKNOWN audit table missing or unsupported" >&2; exit 3 ;;
esac
