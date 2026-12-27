#!/bin/sh
set -eu
dump=${1:?Specify the archive}
dest=${2:?Specify a new database name}
case "$dest" in *[!a-zA-Z0-9_]*) echo 'Invalid database name' >&2; exit 2;; esac
pg_restore --list "$dump" >/dev/null
createdb --template=template0 "$dest"
pg_restore --no-owner --no-privileges --exit-on-error --single-transaction \
    --dbname="$dest" "$dump"
psql -X -v ON_ERROR_STOP=1 -d "$dest" -c \
    'SELECT current_database(), count(*) AS games FROM v_game_statistics;'
