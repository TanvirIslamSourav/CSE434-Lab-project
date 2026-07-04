#!/usr/bin/env bash
#
# clean.sh - remove all generated artifacts
#
set -euo pipefail
PROJECT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
cd "$PROJECT_DIR"

rm -rf build/classes build/dist
echo "Project cleaned."
