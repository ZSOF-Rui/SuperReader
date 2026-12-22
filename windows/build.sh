#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
exec powershell -NoProfile -ExecutionPolicy Bypass -File ./build.ps1 "$@"
