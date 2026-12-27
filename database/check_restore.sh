#!/bin/sh
set -eu
src=${1:?Specify the source database}
dest=${2:?Specify a new database name}
dir=${3:-./backups}
here=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
umask 077
echo "Source: $src"
psql -X -At -v ON_ERROR_STOP=1 -d "$src" -c 'SHOW server_version'
archive=$("$here/backup.sh" "$src" "$dir")
echo "pg_dump -Fc: $(basename "$archive")"
echo "Bytes: $(wc -c < "$archive" | xargs)"
"$here/restore.sh" "$archive" "$dest"
fingerprint() {
    psql -X -qAt -v ON_ERROR_STOP=1 -d "$1" -f "$here/fingerprint.sql" \
        > "$2" 2>&1 || { cat "$2" >&2; exit 1; }
}
fingerprint "$src" "$archive.source"
fingerprint "$dest" "$archive.restored"
diff -u "$archive.source" "$archive.restored"
echo 'MATCH: 10 table fingerprints and 5 sequences'
echo 'RESTORE OK'
