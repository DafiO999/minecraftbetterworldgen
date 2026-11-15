# 1.1.0

## New versions
- Minecraft 1.21 – 1.21.11 (one jar), 26.1.2, 26.2 and 26.3 on NeoForge. The separate Forge 1.20.1 port is discontinued.

## New features
- New settings: Beach Width, River Frequency, River Width, Erosion and Peak Ridges.
- The preview now shows the real biomes and heights for the seed and settings, with zoom.
- Values can be typed next to each slider.
- Share codes: copy and paste settings in the Saved Presets screen.
- `/betterworldgen info` shows the running world's settings and share code.
- Dedicated servers can set the generation of new worlds in `config/betterworldgen/server.json`.
- New built-in presets: Riverlands and Highlands.
- Translations: German, Spanish, French, Brazilian Portuguese, Russian and Simplified Chinese.

## Fixes (new worlds)
- Ocean Amount and Continent Size no longer flatten the terrain. Archipelago worlds now have islands (37% land instead of 0.2%).
- Terrain Roughness below 100% no longer makes chunk generation many times slower.
- Lowering mountains no longer creates inland seas (Flatlands: 62% land instead of 38%). Mountain biomes now appear on mountains.
- Rivers, peaks and plateaus keep matching biomes when Climate Region Size is changed.
- The world spawn is chosen with the modified terrain, so it no longer lands in the ocean.
- The terrain controls only apply to dimensions that use vanilla's Overworld noise; other dimensions with the same height are unaffected.
- A warning is logged when another mod replaces the Overworld noise these controls depend on.

On Minecraft versions through 26.2, worlds created with 1.0.x keep their legacy generator. On 26.3, new chunks use the updated generator and may form seams along existing terrain.
