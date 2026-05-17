#!/usr/bin/env bash
# ═══════════════════════════════════════════════════════════════════════════════
# NexusChat — run.sh
# Convenience wrapper. Delegates to quick-run.sh (client) or run-server.sh.
#
# Usage:
#   bash run.sh           → start client
#   bash run.sh server    → start server
#   bash run.sh server 9090 → start server on custom port
# ═══════════════════════════════════════════════════════════════════════════════
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"

if [ "${1:-}" = "server" ]; then
  exec bash "$ROOT/run-server.sh" "${2:-9090}"
else
  exec bash "$ROOT/quick-run.sh"
fi
