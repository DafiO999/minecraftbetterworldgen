# 1.5.5

## Ready-made worlds
- **Create New World** now opens the World Generation screen first, with 28 ready-made worlds to pick from. Each card shows a small map of what it makes of your seed. You can turn this off on the screen, and it stays away once you set a default preset.
- 13 new presets: Twin Continents, Endless Continents, Survival Island, Fjordlands, Lake Country, Great Divide, Tablelands, Rolling Hills, Wetlands, Tropical Coast, Savanna World, Grand Biomes and Biome Patchwork. The 15 older ones give the same worlds as before.
- Trying a preset no longer loses your own settings: **My Own Mix** brings them back.

## World Generation screen
- New look, with pages at the side, a live map that is always visible, and a search for presets and settings.
- Every setting has a card with a short explanation and a picture that changes with its value.
- Your saved presets and share codes are on a page of their own, **My Presets**.
- New icons, and smoother coasts on the maps.

## Fixes
- New Endless, Region and Island Map worlds start on land on Minecraft 26.3 and 26.4. Before, you could start in the middle of the ocean.
- **Paste Code** no longer deletes a saved preset when you have five or more.
- A damaged presets file is kept as a copy instead of being wiped.
- **Randomize** keeps your other choices.
- The zoom buttons work again after World Size changes the scale of the map.

Existing worlds keep their terrain, biomes and spawn.

# 1.5.4

## Fixes
- Biomes in new worlds follow the layout and climate settings again on Minecraft 1.20.1 to 26.2. Before, there could be ocean biomes on land and forests on the seabed, and the climate settings didn't change the biomes.
- The world preview shows biomes from Biomes O' Plenty, Regions Unexplored and other mods that use TerraBlender or Lithostitched. Before, it showed vanilla biomes in their place.
- The world preview gives modded biomes it doesn't know a color that fits their temperature, so snowy ones are no longer green.

Because of the first fix, the same seed and settings can give a different new world than in 1.5.3 on Minecraft 1.20.1 to 26.2. Existing worlds keep their biomes, so new chunks still line up with explored land.

# 1.5.3

## Fixes for new worlds
- Endless, Region and Island Map worlds now start on land. Large or sparse layouts, and sometimes default Endless worlds, could put you in the middle of the ocean.
- Coasts, seabeds and mountains no longer end in straight walls in planned layouts.
- Planned mountain ranges on Natural worlds are no longer cut off in the middle of dry land.
- A high Ocean Amount no longer fills the ocean with mushroom islands. Minecraft's own mushroom islands stay.
- Enlarged climate regions and continents no longer have square biome borders on Minecraft 1.20.1 to 26.2.

Because of these fixes, the same seed and settings can give a different new world than in 1.5.2. Existing worlds keep their terrain, so new chunks still line up with explored land.

## Other fixes
- `/betterworldgen info` only lists the settings a world uses.
- **Reset** also resets the name on the built-in preset button.

# 1.5.2

- Minecraft 26.4 on Fabric, Forge and NeoForge. NeoForge for 26.4 is still in beta, so the NeoForge 26.4 jar needs NeoForge 26.4.0.31-beta or newer.

# 1.5.1

- New mod icon: the BWG logo over a World Generation preview map, shown in the mod list.

# 1.5.0

## New loaders and versions
- Better World Generation now runs on Fabric and Forge as well as NeoForge: Fabric and Forge on Minecraft 1.20.1, 1.21.1, 26.1.2, 26.2 and 26.3, NeoForge on 1.21.1, 26.1.2, 26.2 and 26.3. The Fabric jars need Fabric API.
- Minecraft 1.20.1 is new, on Fabric and Forge.
- The same seed and settings give the same world on every loader and version.

## Release files
- One jar per Minecraft version and loader, named `betterworldgen-1.5.0+mc<minecraft>-<loader>.jar`. Each one loads only on its own Minecraft version.
- Minecraft 1.21 and 1.21.2 to 1.21.11 no longer get a jar. Worlds on those versions can stay on 1.4.0.

# 1.4.0

## World Generation screen
- Natural worlds (formerly *Classic*) can now have planned mountain ranges: set **Mountains** to *Planned Ranges* in the Mountains tab. The ranges and highlands rise on Minecraft's own land, which keeps its own mountains, coasts and oceans.
- Clearer names and descriptions: World Shape is now **Layout** with *Natural*, *Endless*, *Region* (formerly *Designed Area*) and *Island Map*. Every tab and every choice explains what it does when you point at it.

## Other world generation mods
- Tectonic: new **Other Mods** tab, shown when Tectonic is installed, to choose per world how the two combine. By default Tectonic's land, mountains and rivers now follow the layout, the mountain ranges and the land and river settings. *Tectonic's Terrain* keeps Tectonic's own land instead; the settings that then do nothing are greyed out. Dedicated servers set `tectonic_terrain` in `server.json`. Worlds created before this option keep Tectonic's own terrain.
- Biomes O' Plenty and other TerraBlender biome mods: biomes now follow the planned land and oceans, and Temperature, Humidity, Climate Region Size and Beach Width work with them. Before, their biomes ignored the land-shape and climate settings, putting land biomes in planned oceans.
- Terralith: ocean and land biomes no longer drift off the coastlines when Ocean Amount or Continent Size is changed.
- Tectonic: with *Tectonic's Terrain*, the land-shape settings no longer put ocean biomes on Tectonic's land.
- On Minecraft 26.3, the climate settings no longer change Nether biomes.
- Worlds without other world generation mods generate exactly as before.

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
