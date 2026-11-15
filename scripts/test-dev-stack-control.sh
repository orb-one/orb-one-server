#!/usr/bin/env bash
set -euo pipefail

readonly SCRIPT_DIR=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)
readonly CONTROL_SCRIPT="$SCRIPT_DIR/dev-stack-control.sh"

set +e
output=$(bash -s -- invalid < "$CONTROL_SCRIPT" 2>&1)
status=$?
set -e

[[ "$status" -eq 1 ]]
[[ "$output" == *'Usage: dev-stack-control.sh on|off'* ]]
[[ "$output" != *'BASH_SOURCE'* ]]

printf 'dev-stack-control entrypoint tests passed.\n'
