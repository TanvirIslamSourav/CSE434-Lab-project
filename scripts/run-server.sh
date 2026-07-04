#!/usr/bin/env bash
#
# run-server.sh - start the RMI registry + server in one terminal
#
set -euo pipefail
PROJECT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
cd "$PROJECT_DIR"

if [ ! -d build/classes ] || [ -z "$(ls -A build/classes 2>/dev/null)" ]; then
    echo "No build found - running compile.sh first..."
    bash scripts/compile.sh
fi

# Optional override of the registry port
RMI_PORT="${RMI_PORT:-1099}"
SERVER_NAME="${SERVER_NAME:-University Attendance Server}"

echo "Starting AttendanceServer (registry on port $RMI_PORT) ..."
RMI_PORT="$RMI_PORT" SERVER_NAME="$SERVER_NAME" \
    java -cp build/classes com.attendance.server.ServerLauncher
