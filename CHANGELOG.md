# 1.3.0

## World Generation screen
- New layout that adapts to the window and GUI scale: the world preview is always shown and resizes with the space, the settings list scrolls when it does not fit, and tabs and buttons switch to icons when their labels do not fit. Down to the 320×240 that the largest GUI scales give.
- Every setting has a small picture of what its value does to the world, such as a small, medium or tall mountain for Mountain Height or more and wider rivers. A gold frame marks settings changed from their default.
- World Shape is chosen with one button per shape. The mouse wheel zooms the preview.
- Much faster screen: the preview map and icons are drawn as textures instead of thousands of rectangles (on Minecraft 26.3 the screen went from about 11 to full frame rate), and the preview fills in from the center outwards: a rough map within a fraction of a second, then the detailed map spreading from spawn, instead of a progress bar.
- World generation is unchanged from 1.2.0: the same seed and settings give the same world.

# 1.2.0

## World designer
- Design a world's layout before generating it. Choose the world shape (Endless, Designed Area with normal generation outside, or Island Map surrounded by ocean), the world size, and the number and size of continents. Coastline detail, islands, lakes, mountain ranges (count, length, width), highlands and hilliness are also options.
- The live preview shows the planned world, outlines the designed area and zooms to fit it. Reroll Layout picks a new arrangement with the same options.
- The plan steers vanilla's own terrain inputs instead of overriding terrain. Planned ranges become real mountains with mountain biomes, while the land between them stays plains, forests and hills, so more mountain ranges no longer turns the whole world into mountains.
- New presets: Pangaea, Continents, Island Map, Island Chains.
- Much wider option ranges: worlds up to 65,536 blocks, up to 32 continents of 100–16,000 blocks, up to 20 mountain ranges per continent, three times as many islands, lakes and highlands. Advanced sliders reach 300–600 % (or ±2 for biases). Mountains at 300 % height still stay below the build limit.
- The existing sliders move to Advanced tabs. Ocean amount, continent size, mountain amount and mountain size are decided by the plan in designed worlds.
- Share codes are now `BWG2.` codes (block distances need more room); `BWG1.` codes still work.

## Release files
- Exactly four jars: `1.21.x` (every 1.21 release, 1.21 – 1.21.11), `26.1.2`, `26.2` and `26.3`. Each one only loads on the Minecraft versions it was verified for; the 26.2 and 26.3 jars no longer claim future 26.2.x / 26.3.x hotfixes.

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
