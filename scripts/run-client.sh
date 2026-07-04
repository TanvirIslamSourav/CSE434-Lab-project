#!/usr/bin/env bash
#
# run-client.sh - launch the Swing GUI client
#
set -euo pipefail
PROJECT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
cd "$PROJECT_DIR"

if [ ! -d build/classes ] || [ -z "$(ls -A build/classes 2>/dev/null)" ]; then
    echo "No build found - running compile.sh first..."
    bash scripts/compile.sh
fi

RMI_HOST="${RMI_HOST:-localhost}"
RMI_PORT="${RMI_PORT:-1099}"
CLIENT_TAG="${CLIENT_TAG:-faculty-$(hostname)}"

echo "Launching client  -> $RMI_HOST:$RMI_PORT  (tag=$CLIENT_TAG)"
RMI_HOST="$RMI_HOST" RMI_PORT="$RMI_PORT" CLIENT_TAG="$CLIENT_TAG" \
    java -cp build/classes com.attendance.client.ClientLauncher
