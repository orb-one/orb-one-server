#!/usr/bin/env bash
set -euo pipefail

readonly COMPOSE_PROJECT=orb-one-server

fail() {
  printf 'ERROR: %s\n' "$*" >&2
  return 1
}

read_env_value() {
  local key=$1 file=$2
  sed -n "s/^${key}=//p" "$file" | tail -n 1
}

validate_port() {
  local name=$1 value=$2
  if [[ ! "$value" =~ ^[0-9]{1,5}$ ]] \
      || ((10#$value < 1 || 10#$value > 65535)); then
    fail "$name must be a valid TCP port."
    return 1
  fi
}

wait_until_ready() {
  local app_port=$1 management_port=$2 attempt

  for attempt in $(seq 1 20); do
    if curl --fail --silent --show-error --output /dev/null \
        --connect-timeout 2 --max-time 5 \
        "http://127.0.0.1:${management_port}/actuator/health/readiness" \
      && curl --fail --silent --show-error --output /dev/null \
        --connect-timeout 2 --max-time 5 \
        "http://127.0.0.1:${app_port}/auth/csrf"; then
      return 0
    fi
    if ((attempt < 20)); then sleep 3; fi
  done

  return 1
}

restore_previous_image() {
  local previous_image=$1 deploy_dir=$2 env_file=$3
  local app_port=$4 management_port=$5

  [[ -n "$previous_image" ]] || return 1
  printf 'Restoring previous deployment image.\n' >&2
  ORBONE_SERVER_IMAGE="$previous_image" docker compose \
    -f "$deploy_dir/docker-compose.yml" \
    -f "$deploy_dir/docker-compose.image.yml" \
    -p "$COMPOSE_PROJECT" \
    --env-file "$env_file" \
    up -d --no-build --remove-orphans orbone-server \
    || return 1
  wait_until_ready "$app_port" "$management_port"
}

deploy_image() {
  local deploy_dir=${1:-} env_file=${2:-} image_ref=${3:-}
  local revision=${4:-} stage=${5:-}
  local app_port management_port previous_image stage_dir docker_config

  [[ "$deploy_dir" =~ ^/[A-Za-z0-9._/-]+$ ]] \
    || { fail 'Deployment directory is invalid.'; return 1; }
  [[ "$env_file" =~ ^/[A-Za-z0-9._/-]+$ ]] \
    || { fail 'Deployment environment file path is invalid.'; return 1; }
  [[ "$image_ref" =~ ^ghcr\.io/[a-z0-9._/-]+@sha256:[0-9a-f]{64}$ ]] \
    || { fail 'Deployment image reference must use an immutable GHCR digest.'; return 1; }
  [[ "$revision" =~ ^[0-9a-f]{40}$ ]] \
    || { fail 'Deployment revision is invalid.'; return 1; }
  [[ "$stage" =~ ^\.cache/orbone-deploy/[0-9]+-[0-9]+$ ]] \
    || { fail 'Deployment staging directory is invalid.'; return 1; }

  stage_dir="$HOME/$stage"
  docker_config="$stage_dir/docker-config"

  [[ -f "$env_file" ]] || { fail 'Deployment environment file does not exist.'; return 1; }
  [[ -f "$stage_dir/docker-compose.yml" ]] \
    || { fail 'Base Compose file is missing from the deployment stage.'; return 1; }
  [[ -f "$stage_dir/docker-compose.image.yml" ]] \
    || { fail 'Image Compose override is missing from the deployment stage.'; return 1; }
  [[ -f "$docker_config/config.json" ]] \
    || { fail 'Temporary GHCR authentication is missing.'; return 1; }

  app_port=$(read_env_value APP_HOST_PORT "$env_file")
  management_port=$(read_env_value MANAGEMENT_HOST_PORT "$env_file")
  validate_port APP_HOST_PORT "$app_port" || return 1
  validate_port MANAGEMENT_HOST_PORT "$management_port" || return 1

  mkdir -p "$deploy_dir"
  [[ ! -L "$deploy_dir" ]] \
    || { fail 'Refusing a symlinked deployment directory.'; return 1; }
  previous_image=
  if [[ -f "$deploy_dir/.deployment-image" ]]; then
    previous_image=$(<"$deploy_dir/.deployment-image")
    [[ "$previous_image" =~ ^ghcr\.io/[a-z0-9._/-]+@sha256:[0-9a-f]{64}$ ]] \
      || { fail 'Recorded deployment image is invalid.'; return 1; }
  fi
  install -m 600 "$stage_dir/docker-compose.yml" "$deploy_dir/docker-compose.yml"
  install -m 600 "$stage_dir/docker-compose.image.yml" \
    "$deploy_dir/docker-compose.image.yml"

  cd "$deploy_dir"
  DOCKER_CONFIG="$docker_config" ORBONE_SERVER_IMAGE="$image_ref" docker compose \
    -f "$deploy_dir/docker-compose.yml" \
    -f "$deploy_dir/docker-compose.image.yml" \
    -p "$COMPOSE_PROJECT" \
    --env-file "$env_file" \
    config --quiet
  DOCKER_CONFIG="$docker_config" ORBONE_SERVER_IMAGE="$image_ref" docker compose \
    -f "$deploy_dir/docker-compose.yml" \
    -f "$deploy_dir/docker-compose.image.yml" \
    -p "$COMPOSE_PROJECT" \
    --env-file "$env_file" \
    pull orbone-server
  rm -rf -- "$stage_dir"
  if ! ORBONE_SERVER_IMAGE="$image_ref" docker compose \
      -f "$deploy_dir/docker-compose.yml" \
      -f "$deploy_dir/docker-compose.image.yml" \
      -p "$COMPOSE_PROJECT" \
      --env-file "$env_file" \
      up -d --no-build --remove-orphans; then
    if restore_previous_image \
        "$previous_image" "$deploy_dir" "$env_file" \
        "$app_port" "$management_port"; then
      fail 'New deployment failed to start; previous image was restored.'
      return 1
    fi
    fail 'New deployment failed to start and no healthy rollback was available.'
    return 1
  fi

  if wait_until_ready "$app_port" "$management_port"; then
    printf '%s\n' "$revision" > .deployment-revision.tmp
    mv .deployment-revision.tmp .deployment-revision
    printf '%s\n' "$image_ref" > .deployment-image.tmp
    mv .deployment-image.tmp .deployment-image
    printf 'Development deployment is ready.\n'
    return 0
  fi

  if [[ -n "$previous_image" ]]; then
    printf 'New deployment failed readiness.\n' >&2
    if restore_previous_image \
        "$previous_image" "$deploy_dir" "$env_file" \
        "$app_port" "$management_port"; then
      fail 'New deployment failed readiness; previous image was restored.'
      return 1
    fi
    fail 'New deployment and automatic rollback both failed readiness.'
    return 1
  fi

  fail 'Development server did not become ready within 60 seconds.'
}

if [[ "${BASH_SOURCE[0]}" == "$0" ]]; then
  deploy_image "$@"
fi
