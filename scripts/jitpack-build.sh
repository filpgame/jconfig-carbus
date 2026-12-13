#!/usr/bin/env bash
# Asks JitPack to build a released version, waits for the build and checks that every
# published module is served at that version.
set -euo pipefail

version="${1:?usage: scripts/jitpack-build.sh VERSION}"
repo="com.github.filpgame/jconfig-carbus"
base="https://jitpack.io/com/github/filpgame/jconfig-carbus"
timeout_s="${JITPACK_TIMEOUT_S:-1500}"
interval_s="${JITPACK_INTERVAL_S:-20}"

deadline=$(( $(date +%s) + timeout_s ))
while :; do
    status="$(curl -sS -m 120 "https://jitpack.io/api/builds/$repo/$version" 2>/dev/null \
        | jq -r '.status // empty' 2>/dev/null || true)"
    if [ -z "$status" ] || [ "$status" = none ]; then
        status="$(curl -sS -m 120 "https://jitpack.io/api/builds/$repo" 2>/dev/null \
            | jq -r --arg v "$version" '.["com.github.filpgame"]["jconfig-carbus"][$v] // empty' \
                2>/dev/null || true)"
    fi
    if [ "$status" = "ok" ]; then
        echo "jitpack: build $version ok"
        break
    fi
    if printf '%s' "$status" | grep -qiE 'error|fail'; then
        echo "jitpack: build $version ended with status=$status" >&2
        echo "jitpack: log at $base/$version/build.log" >&2
        exit 1
    fi
    if [ "$(date +%s)" -ge "$deadline" ]; then
        echo "jitpack: build $version still status=${status:-unknown} after ${timeout_s}s" >&2
        echo "jitpack: log at $base/$version/build.log" >&2
        exit 1
    fi
    echo "jitpack: status=${status:-unknown}, checking again in ${interval_s}s"
    sleep "$interval_s"
done

for module in vdbus-client carbus catalog; do
    ext=aar
    [ "$module" = catalog ] && ext=jar
    for file in "$module-$version.pom" "$module-$version.module" "$module-$version.$ext"; do
        code="$(curl -sS -L -o /dev/null -w '%{http_code}' -m 300 "$base/$module/$version/$file")"
        if [ "$code" != 200 ]; then
            echo "jitpack: $module/$version/$file answered HTTP $code" >&2
            exit 1
        fi
    done
    pom_version="$(curl -sS -L -m 120 "$base/$module/$version/$module-$version.pom" \
        | sed -n 's:.*<version>\(.*\)</version>.*:\1:p' | head -n 1)"
    if [ "$pom_version" != "$version" ]; then
        echo "jitpack: $module POM declares version '$pom_version', expected '$version'" >&2
        exit 1
    fi
    echo "jitpack: $module $version served"
done
