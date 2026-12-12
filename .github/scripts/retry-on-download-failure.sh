#!/usr/bin/env bash
# Runs a CI command. If it fails and its output shows a download failure (a server throttling, timing out, dropping
# the connection or sending a cut-off file), waits a minute and runs it once more. Any other failure fails at once.
# Gradle, ForgeGradle's Minecraft setup, NeoForge's runtime and Loom all download on their own, so one pattern covers
# the messages each of them prints.
# Usage: .github/scripts/retry-on-download-failure.sh <command> [args...]
set +e -uo pipefail  # handles failures itself, even if started with -e
pattern='status code (429|5[0-9]{2})|returned (429|5[0-9]{2})|could not (get|head) |could not resolve plugin artifact'
pattern+='|timed out|timeoutexception|connection (reset|refused|closed)|rst_stream|goaway|ioexception: (closed|premature)'
pattern+='|unknownhostexception|could not parse pom|in any repository'
log=$(mktemp)
for attempt in 1 2; do
    "$@" 2>&1 | tee "$log"
    status=${PIPESTATUS[0]}
    if [ "$status" = 0 ]; then exit 0; fi
    if [ "$attempt" = 2 ] || ! grep -qiE "$pattern" "$log"; then exit "$status"; fi
    echo "::warning::A download failed; running again in 60 seconds."
    sleep 60
done
