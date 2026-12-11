#!/usr/bin/env bash
# Takes the mod page screenshots: for each scene in a scenes file, starts a fullscreen client that creates the world,
# moves a spectator camera to each of the scene's cameras and screenshots it (see client/ClientShowcase.java).
# Usage: scripts/showcase.sh <scenes.json> [target, e.g. 26.3-neoforge] [scene ...]
# Screenshots land next to the scenes file as <scene>-<camera>.png.
set -euo pipefail
cd "$(dirname "$0")/.."
scenes="$(realpath "$1")"
version="${2:-26.3-neoforge}"
shift $(( $# >= 2 ? 2 : 1 ))
names=("$@")
if [ ${#names[@]} -eq 0 ]; then
    mapfile -t names < <(python3 -c 'import json,sys; [print(s["name"]) for s in json.load(open(sys.argv[1]))]' "$scenes")
fi
out="$(dirname "$scenes")"
game="versions/$version/run/showcase"
mkdir -p "$game/screenshots"
# Fullscreen for 16:9 shots at the monitor's resolution; no first-launch screens, no sound.
cat > "$game/options.txt" <<OPTIONS
onboardAccessibility:false
tutorialStep:none
skipMultiplayerWarning:true
joinedFirstServer:true
soundCategory_master:0.0
enableVsync:true
fullscreen:true
inactivityFpsLimit:"minimized"
pauseOnLostFocus:false
renderDistance:32
simulationDistance:12
renderClouds:"false"
OPTIONS
for name in "${names[@]}"; do
    before="$(ls "$game/screenshots")"
    log="$game/showcase-$name.log"
    ./gradlew ":$version:runShowcase" -Pshowcase="$scenes" -PshowcaseScene="$name" --console=plain > "$log" 2>&1 || true
    grep -o "BWG-SHOWCASE result=.*" "$log" || { echo "[$name] no result, see $log"; continue; }
    n=0
    for file in $(ls "$game/screenshots" | sort); do
        if ! grep -qxF "$file" <<< "$before"; then
            n=$((n + 1))
            cp "$game/screenshots/$file" "$out/$name-$n.png"
            echo "[$name] $out/$name-$n.png"
        fi
    done
done
