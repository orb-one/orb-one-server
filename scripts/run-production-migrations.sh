#!/usr/bin/env bash

set -euo pipefail

if [ "$#" -ne 1 ]; then
  echo "Usage: $0 /absolute/path/to/.env.production.docker" >&2
  exit 64
fi

ENV_FILE=$1
COMPOSE_PROJECT=${COMPOSE_PROJECT:-orb-one-production}
COMPOSE_FILE=${COMPOSE_FILE:-docker-compose.yml}
MIGRATE_USERNAME=orb_migrate

if [ ! -f "$ENV_FILE" ]; then
  echo "Production environment file not found: $ENV_FILE" >&2
  exit 66
fi

if [[ ! "${ORB_MIGRATE_PASSWORD:-}" =~ ^[0-9a-f]{64}$ ]]; then
  echo "ORB_MIGRATE_PASSWORD must contain a 64-character lowercase hexadecimal password." >&2
  exit 65
fi

flyway_enabled=$(sed -n 's/^SPRING_FLYWAY_ENABLED=//p' "$ENV_FILE" | tail -n 1)
if [ "$flyway_enabled" != "false" ]; then
  echo "SPRING_FLYWAY_ENABLED must be false for normal production startup." >&2
  exit 65
fi

bash ./mvnw clean package -DskipTests
docker compose -f "$COMPOSE_FILE" -p "$COMPOSE_PROJECT" --env-file "$ENV_FILE" \
  build orbone-server

SPRING_FLYWAY_ENABLED=true \
SPRING_FLYWAY_USER=$MIGRATE_USERNAME \
SPRING_FLYWAY_PASSWORD=$ORB_MIGRATE_PASSWORD \
APP_MIGRATION_ONLY_ENABLED=true \
  docker compose -f "$COMPOSE_FILE" -p "$COMPOSE_PROJECT" --env-file "$ENV_FILE" \
    run --rm --no-deps \
      -e SPRING_FLYWAY_ENABLED \
      -e SPRING_FLYWAY_USER \
      -e SPRING_FLYWAY_PASSWORD \
      -e APP_MIGRATION_ONLY_ENABLED \
      -e SPRING_MAIN_WEB_APPLICATION_TYPE=none \
      orbone-server

unset ORB_MIGRATE_PASSWORD SPRING_FLYWAY_PASSWORD APP_MIGRATION_ONLY_ENABLED
echo "Production Flyway migration completed."
