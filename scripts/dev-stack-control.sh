#!/usr/bin/env bash
set -euo pipefail

# Operate existing deployment identities, never Compose files from this checkout.
readonly DEV_PROJECT=orb-one-server
readonly APP_SERVICE=orbone-server
readonly DB_SERVICE=orbone-mariadb

fail() {
  printf 'ERROR: %s\n' "$*" >&2
  return 1
}

find_container() {
  local service=$1 ids
  ids=$(timeout 15s docker ps -aq \
    --filter "label=com.docker.compose.project=$DEV_PROJECT" \
    --filter "label=com.docker.compose.service=$service" \
    --filter 'label=com.docker.compose.oneoff=False') || return 1
  if [[ -z "$ids" ]]; then
    fail "No existing dev $service container. Run dev-deploy first."
    return 1
  fi
  if [[ "$ids" == *$'\n'* ]]; then
    fail "Multiple dev $service containers; refusing an ambiguous target."
    return 1
  fi
  printf '%s\n' "$ids"
}

container_state() {
  timeout 15s docker inspect --format '{{.State.Status}}' "$1"
}

container_health() {
  timeout 15s docker inspect \
    --format '{{if .State.Health}}{{.State.Health.Status}}{{else}}none{{end}}' "$1"
}

validate_controllable_state() {
  local service=$1 state=$2
  case "$state" in
    running|exited|created) ;;
    *) fail "Dev $service state is $state; refusing control."; return 1 ;;
  esac
}

stop_container() {
  local service=$1 container=$2 state=$3
  case "$state" in
    exited|created)
      printf 'Dev %s is already off.\n' "$service"
      return 0
      ;;
    running) ;;
  esac

  timeout 45s docker stop --time 30 "$container" >/dev/null || return 1
  state=$(container_state "$container") || return 1
  [[ "$state" == exited ]] || {
    fail "Dev $service stop did not complete; state=$state."
    return 1
  }
  printf 'Dev %s stopped.\n' "$service"
}

start_database() {
  local container=$1 state=$2 health attempt
  case "$state" in
    running) printf 'Dev DB is running; checking health.\n' ;;
    exited|created) timeout 45s docker start "$container" >/dev/null || return 1 ;;
  esac

  for attempt in $(seq 1 30); do
    state=$(container_state "$container") || return 1
    [[ "$state" == running ]] || {
      fail "Dev DB exited before becoming healthy (state=$state)."
      return 1
    }
    health=$(container_health "$container") || return 1
    if [[ "$health" == healthy ]]; then
      printf 'Dev DB is healthy.\n'
      return 0
    fi
    if [[ "$health" == none ]]; then
      fail 'Dev DB has no health check; refusing to start the app.'
      return 1
    fi
    if ((attempt < 30)); then sleep 2; fi
  done
  fail "Dev DB did not become healthy within 30 bounded checks (health=$health)."
}

published_port() {
  local container=$1 container_port=$2 binding port
  binding=$(timeout 15s docker inspect \
    --format "{{range (index .HostConfig.PortBindings \"$container_port/tcp\")}}{{println .HostPort}}{{end}}" \
    "$container") || return 1
  binding=${binding%%$'\n'*}
  port=$binding
  if [[ ! "$port" =~ ^[0-9]{1,5}$ ]]; then
    fail "Existing app has no valid published port for $container_port/tcp; run dev-deploy first."
    return 1
  fi
  if ((10#$port < 1 || 10#$port > 65535)); then
    fail "Existing app has no valid published port for $container_port/tcp; run dev-deploy first."
    return 1
  fi
  printf '%s\n' "$port"
}

start_application() {
  local container=$1 state=$2 app_port=$3 management_port=$4 attempt
  case "$state" in
    running) printf 'Dev app is running; checking readiness.\n' ;;
    exited|created) timeout 45s docker start "$container" >/dev/null || return 1 ;;
  esac

  for attempt in $(seq 1 20); do
    state=$(container_state "$container") || return 1
    [[ "$state" == running ]] || {
      fail "Dev app exited before readiness (state=$state)."
      return 1
    }
    if curl --fail --silent --show-error --output /dev/null \
        --connect-timeout 2 --max-time 5 \
        "http://127.0.0.1:$management_port/actuator/health/readiness" \
      && curl --fail --silent --show-error --output /dev/null \
        --connect-timeout 2 --max-time 5 "http://127.0.0.1:$app_port/auth/csrf"; then
      printf 'Dev app ready on localhost:%s; management readiness is healthy on localhost:%s.\n' \
        "$app_port" "$management_port"
      return 0
    fi
    if ((attempt < 20)); then sleep 3; fi
  done
  fail 'Dev app did not become ready within 20 bounded checks; inspect app logs.'
}

dev_stack_control() {
  local action=${1:-} app db app_state db_state app_port management_port
  case "$action" in
    on|off) ;;
    *) fail 'Usage: dev-stack-control.sh on|off'; return 1 ;;
  esac

  app=$(find_container "$APP_SERVICE") || return 1
  db=$(find_container "$DB_SERVICE") || return 1
  app_state=$(container_state "$app") || return 1
  db_state=$(container_state "$db") || return 1
  validate_controllable_state app "$app_state" || return 1
  validate_controllable_state DB "$db_state" || return 1

  if [[ "$action" == off ]]; then
    stop_container app "$app" "$app_state" || return 1
    stop_container DB "$db" "$db_state" || return 1
    printf 'Dev stack stopped. Containers and volumes were preserved; the runner was not changed.\n'
    return 0
  fi

  app_port=$(published_port "$app" 8083) || return 1
  management_port=$(published_port "$app" 8084) || return 1
  start_database "$db" "$db_state" || return 1
  start_application "$app" "$app_state" "$app_port" "$management_port"
}

if [[ "${BASH_SOURCE[0]:-$0}" == "$0" ]]; then
  dev_stack_control "$@"
fi
