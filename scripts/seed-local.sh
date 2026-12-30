#!/usr/bin/env bash
# Seed properties against the local docker compose stack.
set -euo pipefail

exec "$(dirname "$0")/seed-properties.sh" \
  "http://localhost:8081" \
  "http://localhost:8080"
