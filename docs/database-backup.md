# PostgreSQL backups and restoration

CineLog's PostgreSQL data lives in a Docker named volume. Backups are separate
custom-format PostgreSQL dumps; they do not contain PostgreSQL login roles or
their passwords. Keep role provisioning and its credentials managed separately
using the procedures in the main README.

## Create a backup

From the repository, run:

```sh
./scripts/backup.sh
```

The script uses `docker compose` to run `pg_dump` in the PostgreSQL container,
then verifies the custom-format dump with `pg_restore --list`. By default it
stores files in `~/cinelog-backups`, outside the application source directory
and Docker volume. Each file is named
`cinelog_YYYY-MM-DD_HHMMSS.dump` and is readable only by its owner.

Set `CINELOG_BACKUP_DIR` to choose another destination. Store backups on a
separate disk or remote-mounted backup location when possible; a backup on the
same host is still vulnerable to host or disk failure. Do not store backups in
the PostgreSQL data volume: volume loss, deletion, or corruption could then
destroy both the database and its backup.

## Retention

The script keeps the 14 newest matching CineLog dump files by default. Change
the count with `CINELOG_BACKUP_RETENTION`:

```sh
CINELOG_BACKUP_RETENTION=30 CINELOG_BACKUP_DIR=/mnt/backups/cinelog \
  ./scripts/backup.sh
```

Retention only considers regular, non-symlink files whose names match
`cinelog_YYYY-MM-DD_HHMMSS.dump` directly inside the configured destination.
It does not remove other files or files in subdirectories.

## Restore a backup

Stop the app first to prevent new viewing records while restoring, then run the
restore script with the exact backup filename and the required confirmation
argument:

```sh
docker compose stop app
./scripts/restore.sh ~/cinelog-backups/cinelog_2026-12-28_210000.dump --confirm
docker compose start app
```

The script prints the target database, checks that the dump is readable, and
creates a fresh backup in `~/cinelog-backups/pre-restore` before changing any
data. `CINELOG_PRE_RESTORE_BACKUP_DIR` can override that location; otherwise
`CINELOG_BACKUP_DIR` sets its parent. If the safety backup fails, restoration
does not proceed.

Restoration clears and recreates objects represented in the dump within the
existing target database. It does not drop or recreate the database, create
roles, or remove/recreate the Docker volume. The existing
`cinelog_migrator` role must be provisioned and have its normal permissions;
the restore runs as that role through the PostgreSQL administrator account.
Restore dumps only into the intended database. A database dump does not restore
PostgreSQL login roles, so separately provision any required roles before
restoring.

## Schedule daily backups

Configure the directory and retention in the scheduler's environment. For
cron, add an entry with absolute paths appropriate to the server:

```cron
15 2 * * * CINELOG_BACKUP_DIR=/mnt/backups/cinelog CINELOG_BACKUP_RETENTION=30 /home/cinelog/CineLog/scripts/backup.sh >> /var/log/cinelog-backup.log 2>&1
```

The cron user must be able to access Docker and write to the destination.
Alternatively, a systemd service can run the script:

```ini
# /etc/systemd/system/cinelog-backup.service
[Unit]
Description=Back up CineLog PostgreSQL database
After=docker.service
Requires=docker.service

[Service]
Type=oneshot
User=cinelog
Environment=CINELOG_BACKUP_DIR=/mnt/backups/cinelog
Environment=CINELOG_BACKUP_RETENTION=30
ExecStart=/home/cinelog/CineLog/scripts/backup.sh
```

Pair it with a timer:

```ini
# /etc/systemd/system/cinelog-backup.timer
[Unit]
Description=Daily CineLog PostgreSQL backup

[Timer]
OnCalendar=daily
Persistent=true

[Install]
WantedBy=timers.target
```

Enable the timer with `sudo systemctl enable --now cinelog-backup.timer`, then
inspect runs with `systemctl status cinelog-backup.timer` and
`journalctl -u cinelog-backup.service`.

## Test restoration safely

Never test a restore against the existing CineLog installation. Use a disposable
PostgreSQL database, separate Compose project and volume, or isolated test
server. The scripts accept `CINELOG_COMPOSE_FILE` to point to a separate Compose
configuration; set `COMPOSE_PROJECT_NAME` as well to isolate its resources.
Provision the required roles there, restore a copy of the dump, and check that
the viewing records and their associated movie information are present and
consistent. Keep the production backup untouched, and remove only the
disposable environment after the test is complete.
