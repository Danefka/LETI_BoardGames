#!/bin/sh
set -eu
umask 077
db=${1:?Specify the source database}
dir=${2:-./backups}
case "$db" in *[!a-zA-Z0-9_]*) echo 'Invalid database name' >&2; exit 2;; esac
mkdir -p "$dir"
dump="$dir/${db}_$(date -u +%Y%m%dT%H%M%SZ)_$$.dump"
pg_dump --format=custom --no-privileges -d "$db" -f "$dump.partial"
pg_restore --list "$dump.partial" >/dev/null
mv "$dump.partial" "$dump"
printf '%s\n' "$dump"
