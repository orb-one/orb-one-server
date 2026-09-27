#!/usr/bin/env bash

set -euo pipefail

if [ "$#" -ne 1 ]; then
  echo "Usage: $0 /absolute/path/to/.env.production.docker" >&2
  exit 64
fi

ENV_FILE=$1
COMPOSE_PROJECT=${COMPOSE_PROJECT:-orb-one-production}
COMPOSE_FILE=${COMPOSE_FILE:-docker-compose.yml}
DB_SERVICE=orbone-mariadb
DATABASE_NAME=orbone
RUNTIME_USERNAME=orbone_prod
ADMIN_USERNAME=orb_admin
MIGRATE_USERNAME=orb_migrate

require_password() {
  local variable_name=$1
  local value=${!variable_name:-}

  if [[ ! "$value" =~ ^[0-9a-f]{64}$ ]]; then
    echo "$variable_name must contain a 64-character lowercase hexadecimal password." >&2
    exit 65
  fi
}

if [ ! -f "$ENV_FILE" ]; then
  echo "Production environment file not found: $ENV_FILE" >&2
  exit 66
fi

require_password ORB_ADMIN_PASSWORD
require_password ORB_MIGRATE_PASSWORD

configured_runtime_username=$(sed -n 's/^DB_USERNAME=//p' "$ENV_FILE" | tail -n 1)
if [ "$configured_runtime_username" != "$RUNTIME_USERNAME" ]; then
  echo "DB_USERNAME must be $RUNTIME_USERNAME before bootstrapping roles." >&2
  exit 65
fi

flyway_enabled=$(sed -n 's/^SPRING_FLYWAY_ENABLED=//p' "$ENV_FILE" | tail -n 1)
if [ "$flyway_enabled" != "false" ]; then
  echo "SPRING_FLYWAY_ENABLED must be false for production." >&2
  exit 65
fi

docker compose -f "$COMPOSE_FILE" -p "$COMPOSE_PROJECT" --env-file "$ENV_FILE" \
  up -d "$DB_SERVICE"

for attempt in $(seq 1 30); do
  if docker compose -f "$COMPOSE_FILE" -p "$COMPOSE_PROJECT" --env-file "$ENV_FILE" \
    exec -T "$DB_SERVICE" sh -lc \
      'mariadb-admin ping -h127.0.0.1 -uroot -p"$MARIADB_ROOT_PASSWORD" --silent' \
      >/dev/null 2>&1; then
    break
  fi

  if [ "$attempt" -eq 30 ]; then
    echo "MariaDB did not become ready within 60 seconds." >&2
    exit 1
  fi

  sleep 2
done

read -r -d '' sql <<SQL || true
CREATE USER IF NOT EXISTS '${ADMIN_USERNAME}'@'%' IDENTIFIED BY '${ORB_ADMIN_PASSWORD}';
ALTER USER '${ADMIN_USERNAME}'@'%' IDENTIFIED BY '${ORB_ADMIN_PASSWORD}';
GRANT ALL PRIVILEGES ON ${DATABASE_NAME}.* TO '${ADMIN_USERNAME}'@'%';

CREATE USER IF NOT EXISTS '${MIGRATE_USERNAME}'@'%' IDENTIFIED BY '${ORB_MIGRATE_PASSWORD}';
ALTER USER '${MIGRATE_USERNAME}'@'%' IDENTIFIED BY '${ORB_MIGRATE_PASSWORD}';
GRANT ALL PRIVILEGES ON ${DATABASE_NAME}.* TO '${MIGRATE_USERNAME}'@'%';

REVOKE ALL PRIVILEGES ON ${DATABASE_NAME}.* FROM '${RUNTIME_USERNAME}'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON ${DATABASE_NAME}.* TO '${RUNTIME_USERNAME}'@'%';
SQL

printf '%s\n' "$sql" | docker compose -f "$COMPOSE_FILE" -p "$COMPOSE_PROJECT" \
  --env-file "$ENV_FILE" exec -T "$DB_SERVICE" sh -lc \
    'mariadb -uroot -p"$MARIADB_ROOT_PASSWORD"'

unset sql ORB_ADMIN_PASSWORD ORB_MIGRATE_PASSWORD
echo "Production database roles are configured."
