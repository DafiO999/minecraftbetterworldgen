#!/usr/bin/env bash
# Generates a fresh world on a dedicated server for one build target and prints the BWG-SELFTEST measurements.
# Usage: scripts/smoke-test.sh <target, e.g. 26.3-fabric> [preset-or-share-code] [seed] [algorithm] [settings-json]
set -euo pipefail
cd "$(dirname "$0")/.."
target="$1"
preset="${2:-vanilla}"
seed="${3:-12345}"
algorithm="${4:-4}"
settings="${5:-{\}}"
dir="versions/$target/run/selftest"
rm -rf "$dir/world" "$dir/logs"
mkdir -p "$dir/config/betterworldgen"
echo "eula=true" > "$dir/eula.txt"
cat > "$dir/server.properties" <<PROPS
level-seed=$seed
online-mode=false
spawn-protection=0
view-distance=4
simulation-distance=4
sync-chunk-writes=false
PROPS
printf '{ "formatVersion": 1, "preset": "%s", "settings": %s, "algorithm": %s }\n' "$preset" "$settings" "$algorithm" > "$dir/config/betterworldgen/server.json"
log="$dir/smoke-$preset-a$algorithm-$(printf %s "$settings" | md5sum | cut -c1-6).log"
./gradlew ":$target:runSelftest" --console=plain > "$log" 2>&1 || true
if grep -q "BWG-SELFTEST result=ok" "$log"; then
    grep -o "BWG-SELFTEST .*" "$log" | sed "s/^/[$target $preset a$algorithm] /"
    if grep -q "chunk_biomes=MISMATCH" "$log"; then
        echo "[$target $preset] FAILED - generated chunks don't have the biomes the settings ask for"
        exit 1
    fi
else
    echo "[$target $preset] FAILED - see $log"
    grep -E "ERROR|Exception|Mixin.*(fail|error)" "$log" | head -20
    echo "--- end of $log"
    tail -n 30 "$log"
    exit 1
fi
