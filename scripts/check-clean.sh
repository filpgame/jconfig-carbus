#!/usr/bin/env bash
# Fails when a tracked file carries a leftover marker of the reverse-engineering workflow
# or a reference to the app this library was extracted from.
set -euo pipefail
cd "$(dirname "$0")/.."

pattern='mycar|vadimbrk|jadx|decompil|from class:|instructions dump|\.p0[0-9]{2}[a-z]|frodrigues\.jconfig'
files=$(git ls-files 2>/dev/null || find . -type f -not -path './.git/*' -not -path '*/build/*' -not -path './.gradle/*')
hits=$(echo "$files" | grep -vE '^(\./)?scripts/check-clean\.sh$' | xargs -d '\n' grep -nIiE "$pattern" -- 2>/dev/null || true)

if [ -n "$hits" ]; then
    echo "check-clean: forbidden markers found:" >&2
    echo "$hits" >&2
    exit 1
fi
echo "check-clean: ok"
