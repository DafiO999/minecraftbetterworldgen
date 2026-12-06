# Better World Generation

Design your Overworld right from the **Create New World** screen. Plan continents, islands and mountain ranges, or fine-tune vanilla's terrain and climate, and see a live map of the result before you generate. Your world stays seed-based: Minecraft still builds the terrain, caves and biomes.

## World Designer
- **Layout:** **Natural** (Minecraft places the land), **Endless** planned continents, a **Region** up to 65,536 blocks across with normal terrain beyond it, or an **Island Map** surrounded by ocean.
- **Planned layouts:** number and size of continents, ocean between them, coastline detail, islands and lakes. **Reroll Layout** picks a new arrangement.
- **Mountains:** number of ranges, their length and width, highland plateaus and hilliness. Natural worlds can add planned ranges on top of Minecraft's own mountains.

## Advanced Sliders
With the **Natural** layout, adjust vanilla's generation directly. At **Vanilla**, every slider leaves generation unchanged.
- **Land & Water:** ocean amount, continent size, ocean depth, beach width, river frequency and width.
- **Terrain:** mountain amount, height and size, roughness, erosion, peak ridges.
- **Climate & Biomes:** temperature, humidity, climate region size.

## Preview and Tools
- Live, zoomable preview of the real terrain and biomes for your seed. It fills in from spawn outward as you change settings.
- Every setting shows a small picture of its effect, and the screen fits any window size and GUI scale.
- 15 built-in presets, your own saved presets, a default preset for new worlds, **Reset** and **Randomize**.
- Share settings with codes. `/betterworldgen info` shows a world's settings.
- Dedicated servers can set generation for new worlds in `config/betterworldgen/server.json`.

## How to Use
1. Select **Create New World → World → World Generation…**
2. Pick a layout or preset, adjust the settings and check the preview.
3. Select **Done**, then create the world.

Each world keeps its own settings. Only the Overworld changes; the Nether and End stay vanilla.

**Requires NeoForge.** One JAR covers Minecraft 1.21–1.21.11, with separate JARs for 26.1.2, 26.2 and 26.3.

## Compatibility
Better World Generation works alongside other world generation mods instead of replacing them:
- **Terralith:** your layout, terrain and climate settings apply, and Terralith's biomes fill your layout.
- **Biomes O' Plenty and other TerraBlender biome mods:** every setting applies, and their biomes follow your land, oceans and climate.
- **Tectonic:** an **Other Mods** tab appears in the World Generation screen. Choose **Follow Layout** (the default) to build Tectonic's land, mountains and rivers on your layout and settings, or **Tectonic's Terrain** to keep Tectonic's own land. Tectonic always keeps its own ocean depth, mountain height and peaks. Settings that do nothing with your choice are greyed out. Worlds created before 1.4.0 keep Tectonic's own terrain, so no seams appear.
- Mods or data packs that replace the Overworld in other ways may ignore some settings. The preview always shows what will generate.

Extreme settings can produce unusual terrain, so check the preview before you create the world.
