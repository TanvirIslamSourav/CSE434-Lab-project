#!/usr/bin/env bash
#
# compile.sh - build the entire AttendanceManagementSystem project
#
# Usage:
#   ./scripts/compile.sh
#
# Output:
#   build/classes/ - all compiled .class files
#
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
cd "$PROJECT_DIR"

mkdir -p build/classes

echo "[1/2] Compiling production sources..."
javac -d build/classes -encoding UTF-8 common/*.java server/*.java client/*.java

echo "[2/2] Compiling developer smoke test..."
javac -d build/classes -cp build/classes -encoding UTF-8 scripts/*.java

echo ""
echo "Build OK. Classes are in build/classes/"
echo "Run server with: ./scripts/run-server.sh"
echo "Run client with: ./scripts/run-client.sh"
