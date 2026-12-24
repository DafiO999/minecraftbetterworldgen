#!/usr/bin/env bash
# Measures many generation settings in one dedicated-server start per build target: each scenario in the JSON file
# gets its own noise router in memory (like the world preview), so a full list takes seconds instead of a server start
# each. Several targets run in parallel in one Gradle call.
# The world itself uses [world-settings-json]; its preview is compared with it column by column (preview_match).
# Usage: scripts/design-test.sh <target[,target...], e.g. 26.3-fabric> [scenarios.json] [seed] [world-settings-json]
set -euo pipefail
cd "$(dirname "$0")/.."
IFS=',' read -r -a versions <<< "$1"
scenarios="${2:-scripts/design-scenarios.json}"
seed="${3:-12345}"
world_settings="${4:-{\}}"
tasks=()
port=25600
for version in "${versions[@]}"; do
    port=$((port + 1))
    dir="versions/$version/run/selftest"
    rm -rf "$dir/world" "$dir/logs"
    mkdir -p "$dir/config/betterworldgen"
    echo "eula=true" > "$dir/eula.txt"
    # Own port per version (they run in parallel); no watchdog, the scenario list runs inside one server tick.
    printf 'level-seed=%s\nserver-port=%s\nmax-tick-time=-1\nonline-mode=false\nview-distance=4\nsimulation-distance=4\nsync-chunk-writes=false\n' "$seed" "$port" > "$dir/server.properties"
    printf '{ "formatVersion": 1, "preset": "vanilla", "settings": %s }\n' "$world_settings" > "$dir/config/betterworldgen/server.json"
    cp "$scenarios" "$dir/config/betterworldgen/selftest.json"
    tasks+=(":$version:runSelftest")
done
gradle_log="build/design-test-gradle.log"
mkdir -p build
./gradlew "${tasks[@]}" --parallel --continue --console=plain > "$gradle_log" 2>&1 || true
status=0
for version in "${versions[@]}"; do
    dir="versions/$version/run/selftest"
    rm -f "$dir/config/betterworldgen/selftest.json"
    log="$dir/logs/latest.log"
    if [ -f "$log" ] && grep -q "BWG-SELFTEST result=ok" "$log"; then
        grep -o "BWG-SELFTEST \(world\|preview_match\|scenario\|spawn\|chunk_ms\|chunk_biomes\).*" "$log" | sed "s/^BWG-SELFTEST /[$version] /"
        if grep -q "\(preview_match\|chunk_biomes\)=MISMATCH" "$log"; then status=1; fi
    else
        echo "[$version] FAILED - see $log and $gradle_log"
        grep -hE "ERROR|Exception|error:" "$log" "$gradle_log" 2>/dev/null | head -10
        echo "--- end of $gradle_log"
        tail -n 30 "$gradle_log"
        status=1
    fi
done
exit $status
