#!/usr/bin/env bash
# One command for every enforced standard. Used by humans, Claude Code hooks and CI.
set -euo pipefail
cd "$(dirname "$0")"

./gradlew check --console=plain

if command -v gitleaks >/dev/null 2>&1; then
  gitleaks detect --no-banner --redact
else
  echo "WARNING: gitleaks not installed; secret scan skipped (CI must run it)." >&2
fi
