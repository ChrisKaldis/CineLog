#!/usr/bin/env bash

set -Eeuo pipefail
umask 077

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd -- "$SCRIPT_DIR/.." && pwd)"
COMPOSE_FILE="${CINELOG_COMPOSE_FILE:-$PROJECT_ROOT/docker-compose.yaml}"
COMPOSE=(docker compose --project-directory "$PROJECT_ROOT" -f "$COMPOSE_FILE")

BACKUP_DIR="${CINELOG_BACKUP_DIR:-${HOME:?HOME must be set}/cinelog-backups}"
RETENTION="${CINELOG_BACKUP_RETENTION:-14}"

if [[ ! "$RETENTION" =~ ^[1-9][0-9]{0,8}$ ]]; then
    printf 'Error: CINELOG_BACKUP_RETENTION must be a positive integer.\n' >&2
    exit 2
fi

if ! mkdir -p -- "$BACKUP_DIR"; then
    printf 'Error: could not create backup directory: %s\n' "$BACKUP_DIR" >&2
    exit 1
fi

TIMESTAMP="$(date '+%Y-%m-%d_%H%M%S')"
BACKUP_FILE="$BACKUP_DIR/cinelog_${TIMESTAMP}.dump"
if [[ -e "$BACKUP_FILE" ]]; then
    printf 'Error: backup already exists: %s\n' "$BACKUP_FILE" >&2
    exit 1
fi

TEMP_FILE="$(mktemp "$BACKUP_DIR/.cinelog_${TIMESTAMP}.dump.XXXXXX")"
trap 'rm -f -- "${TEMP_FILE:-}"' EXIT
chmod 600 -- "$TEMP_FILE"

"${COMPOSE[@]}" exec -T postgres sh -c \
    'exec pg_dump --username=postgres --dbname="$POSTGRES_DB" --format=custom' \
    > "$TEMP_FILE"

if ! "${COMPOSE[@]}" exec -T -i postgres pg_restore --list < "$TEMP_FILE" > /dev/null; then
    printf 'Error: generated backup could not be read by pg_restore.\n' >&2
    exit 1
fi

chmod 600 -- "$TEMP_FILE"
if ! mv --no-clobber -- "$TEMP_FILE" "$BACKUP_FILE"; then
    printf 'Error: could not finalize backup: %s\n' "$BACKUP_FILE" >&2
    exit 1
fi
if [[ -e "$TEMP_FILE" ]]; then
    printf 'Error: backup already exists: %s\n' "$BACKUP_FILE" >&2
    exit 1
fi
TEMP_FILE=''

shopt -s nullglob
BACKUPS=()
for file in "$BACKUP_DIR"/cinelog_*.dump; do
    name="${file##*/}"
    if [[ -f "$file" && ! -L "$file" && "$name" =~ ^cinelog_[0-9]{4}-[0-9]{2}-[0-9]{2}_[0-9]{6}\.dump$ ]]; then
        BACKUPS+=("$name")
    fi
done

if ((${#BACKUPS[@]} > RETENTION)); then
    mapfile -t BACKUPS < <(printf '%s\n' "${BACKUPS[@]}" | LC_ALL=C sort -r)
    for ((index = RETENTION; index < ${#BACKUPS[@]}; index++)); do
        rm -- "$BACKUP_DIR/${BACKUPS[index]}"
    done
fi

printf 'Backup created: %s\n' "$BACKUP_FILE"
