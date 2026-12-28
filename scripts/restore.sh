#!/usr/bin/env bash

set -Eeuo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd -- "$SCRIPT_DIR/.." && pwd)"
COMPOSE_FILE="${CINELOG_COMPOSE_FILE:-$PROJECT_ROOT/docker-compose.yaml}"
COMPOSE=(docker compose --project-directory "$PROJECT_ROOT" -f "$COMPOSE_FILE")

usage() {
    printf 'Usage: %s BACKUP_FILE --confirm\n' "${0##*/}" >&2
    exit 2
}

if (($# != 2)) || [[ "$2" != '--confirm' ]]; then
    usage
fi

BACKUP_FILE="$1"
if [[ ! -f "$BACKUP_FILE" || ! -r "$BACKUP_FILE" ]]; then
    printf 'Error: backup file does not exist or is not readable: %s\n' "$BACKUP_FILE" >&2
    exit 1
fi

if ! TARGET_DB="$("${COMPOSE[@]}" exec -T postgres sh -c 'printf "%s" "$POSTGRES_DB"')"; then
    printf 'Error: could not determine the target database. Is the PostgreSQL service running?\n' >&2
    exit 1
fi
if [[ -z "$TARGET_DB" ]]; then
    printf 'Error: the target database name is empty.\n' >&2
    exit 1
fi

printf 'Target database: %s\n' "$TARGET_DB"
if ! "${COMPOSE[@]}" exec -T -i postgres pg_restore --list < "$BACKUP_FILE" > /dev/null; then
    printf 'Error: backup could not be validated as a PostgreSQL custom-format dump.\n' >&2
    exit 1
fi

BACKUP_ROOT="${CINELOG_BACKUP_DIR:-${HOME:?HOME must be set}/cinelog-backups}"
PRE_RESTORE_DIR="${CINELOG_PRE_RESTORE_BACKUP_DIR:-$BACKUP_ROOT/pre-restore}"
printf 'Creating a pre-restore backup in %s\n' "$PRE_RESTORE_DIR"
CINELOG_BACKUP_DIR="$PRE_RESTORE_DIR" "$SCRIPT_DIR/backup.sh"

printf 'Restoring %s into %s...\n' "$BACKUP_FILE" "$TARGET_DB"
"${COMPOSE[@]}" exec -T -i postgres \
    pg_restore --username=postgres --role=cinelog_migrator \
    --dbname="$TARGET_DB" --clean --if-exists --no-owner --exit-on-error \
    < "$BACKUP_FILE"
printf 'Restore completed.\n'
