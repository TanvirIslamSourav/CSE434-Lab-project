#!/usr/bin/env bash
#
# run-smoketest.sh - exercise the RMI stack end-to-end (no GUI)
#
set -euo pipefail
PROJECT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
cd "$PROJECT_DIR"

if [ ! -d build/classes ] || [ -z "$(ls -A build/classes 2>/dev/null)" ]; then
    bash scripts/compile.sh
fi

echo "Running headless smoke test..."
java -cp build/classes com.attendance.smoketest.SmokeTest
