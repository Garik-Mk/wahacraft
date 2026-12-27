#!/usr/bin/env bash
set -euo pipefail
root="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
if ! command -v python3 >/dev/null 2>&1; then
    echo "Python 3.8+ is required. Install python3 using your distribution's package manager, then retry." >&2
    exit 1
fi
exec python3 "$root/tools/linux/launcher.py" install "$@"
