#!/usr/bin/env bash
set -euo pipefail

readonly SCRIPT_DIR=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)

# shellcheck source=deploy-image.sh
source "$SCRIPT_DIR/deploy-image.sh"

test_success_records_new_image() {
  local temp_dir deploy_dir env_file stage stage_dir output
  local new_image new_revision

  temp_dir=$(mktemp -d)
  trap 'rm -rf -- "$temp_dir"' RETURN
  export HOME="$temp_dir/home"
  export DOCKER_LOG="$temp_dir/docker.log"

  deploy_dir="$temp_dir/deploy"
  env_file="$temp_dir/deploy.env"
  stage='.cache/orbone-deploy/122-1'
  stage_dir="$HOME/$stage"
  new_image="ghcr.io/orb-one/orb-one-server@sha256:$(printf '2%.0s' {1..64})"
  new_revision=$(printf 'b%.0s' {1..40})

  mkdir -p "$deploy_dir" "$stage_dir/docker-config"
  printf 'APP_HOST_PORT=8083\nMANAGEMENT_HOST_PORT=9083\n' > "$env_file"
  printf 'services: {}\n' > "$stage_dir/docker-compose.yml"
  printf 'services: {}\n' > "$stage_dir/docker-compose.image.yml"
  printf '{}\n' > "$stage_dir/docker-config/config.json"

  docker() {
    printf '%s|%s\n' "${ORBONE_SERVER_IMAGE:-}" "$*" >> "$DOCKER_LOG"
  }

  curl() { return 0; }
  sleep() { :; }

  output=$(deploy_image \
    "$deploy_dir" "$env_file" "$new_image" "$new_revision" "$stage" 2>&1)

  [[ "$output" == *'Development deployment is ready.'* ]]
  [[ "$(<"$deploy_dir/.deployment-image")" == "$new_image" ]]
  [[ "$(<"$deploy_dir/.deployment-revision")" == "$new_revision" ]]
  grep -Fq "$new_image|compose" "$DOCKER_LOG"
  [[ ! -e "$stage_dir" ]]
}

test_rollback_restores_previous_image() {
  local temp_dir deploy_dir env_file stage stage_dir output status
  local previous_image new_image previous_revision new_revision

  temp_dir=$(mktemp -d)
  trap 'rm -rf -- "$temp_dir"' RETURN
  export HOME="$temp_dir/home"
  export DOCKER_LOG="$temp_dir/docker.log"
  export CURL_COUNT_FILE="$temp_dir/curl-count"

  deploy_dir="$temp_dir/deploy"
  env_file="$temp_dir/deploy.env"
  stage='.cache/orbone-deploy/123-1'
  stage_dir="$HOME/$stage"
  previous_image="ghcr.io/orb-one/orb-one-server@sha256:$(printf '1%.0s' {1..64})"
  new_image="ghcr.io/orb-one/orb-one-server@sha256:$(printf '2%.0s' {1..64})"
  previous_revision=$(printf 'a%.0s' {1..40})
  new_revision=$(printf 'b%.0s' {1..40})

  mkdir -p "$deploy_dir" "$stage_dir/docker-config"
  printf 'APP_HOST_PORT=8083\nMANAGEMENT_HOST_PORT=9083\n' > "$env_file"
  printf 'services: {}\n' > "$stage_dir/docker-compose.yml"
  printf 'services: {}\n' > "$stage_dir/docker-compose.image.yml"
  printf '{}\n' > "$stage_dir/docker-config/config.json"
  printf '%s\n' "$previous_image" > "$deploy_dir/.deployment-image"
  printf '%s\n' "$previous_revision" > "$deploy_dir/.deployment-revision"
  printf '0\n' > "$CURL_COUNT_FILE"

  docker() {
    printf '%s|%s\n' "${ORBONE_SERVER_IMAGE:-}" "$*" >> "$DOCKER_LOG"
  }

  curl() {
    local count
    count=$(<"$CURL_COUNT_FILE")
    count=$((count + 1))
    printf '%s\n' "$count" > "$CURL_COUNT_FILE"
    ((count > 20))
  }

  sleep() { :; }

  set +e
  output=$(deploy_image \
    "$deploy_dir" "$env_file" "$new_image" "$new_revision" "$stage" 2>&1)
  status=$?
  set -e

  [[ "$status" -ne 0 ]]
  [[ "$output" == *'previous image was restored.'* ]]
  [[ "$(<"$deploy_dir/.deployment-image")" == "$previous_image" ]]
  [[ "$(<"$deploy_dir/.deployment-revision")" == "$previous_revision" ]]
  grep -Fq "$new_image|compose" "$DOCKER_LOG"
  grep -Fq "$previous_image|compose" "$DOCKER_LOG"
  [[ ! -e "$stage_dir" ]]
}

test_start_failure_restores_previous_image() {
  local temp_dir deploy_dir env_file stage stage_dir output status
  local previous_image new_image previous_revision new_revision

  temp_dir=$(mktemp -d)
  trap 'rm -rf -- "$temp_dir"' RETURN
  export HOME="$temp_dir/home"
  export DOCKER_LOG="$temp_dir/docker.log"

  deploy_dir="$temp_dir/deploy"
  env_file="$temp_dir/deploy.env"
  stage='.cache/orbone-deploy/124-1'
  stage_dir="$HOME/$stage"
  previous_image="ghcr.io/orb-one/orb-one-server@sha256:$(printf '3%.0s' {1..64})"
  new_image="ghcr.io/orb-one/orb-one-server@sha256:$(printf '4%.0s' {1..64})"
  previous_revision=$(printf 'c%.0s' {1..40})
  new_revision=$(printf 'd%.0s' {1..40})

  mkdir -p "$deploy_dir" "$stage_dir/docker-config"
  printf 'APP_HOST_PORT=8083\nMANAGEMENT_HOST_PORT=9083\n' > "$env_file"
  printf 'services: {}\n' > "$stage_dir/docker-compose.yml"
  printf 'services: {}\n' > "$stage_dir/docker-compose.image.yml"
  printf '{}\n' > "$stage_dir/docker-config/config.json"
  printf '%s\n' "$previous_image" > "$deploy_dir/.deployment-image"
  printf '%s\n' "$previous_revision" > "$deploy_dir/.deployment-revision"

  docker() {
    printf '%s|%s\n' "${ORBONE_SERVER_IMAGE:-}" "$*" >> "$DOCKER_LOG"
    if [[ "${ORBONE_SERVER_IMAGE:-}" == "$new_image" && "$*" == *' up '* ]]; then
      return 1
    fi
  }

  curl() { return 0; }
  sleep() { :; }

  set +e
  output=$(deploy_image \
    "$deploy_dir" "$env_file" "$new_image" "$new_revision" "$stage" 2>&1)
  status=$?
  set -e

  [[ "$status" -ne 0 ]]
  [[ "$output" == *'failed to start; previous image was restored.'* ]]
  [[ "$(<"$deploy_dir/.deployment-image")" == "$previous_image" ]]
  [[ "$(<"$deploy_dir/.deployment-revision")" == "$previous_revision" ]]
  grep -Fq "$new_image|compose" "$DOCKER_LOG"
  grep -Fq "$previous_image|compose" "$DOCKER_LOG"
  [[ ! -e "$stage_dir" ]]
}

test_success_records_new_image
test_rollback_restores_previous_image
test_start_failure_restores_previous_image
printf 'deploy-image rollback tests passed.\n'
