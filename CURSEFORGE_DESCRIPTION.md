# Better World Generation

Design your Overworld right from the **Create New World** screen. Plan continents, islands and mountain ranges, or fine-tune vanilla's terrain and climate, and see a live map of the result before you generate. Your world stays seed-based: Minecraft still builds the terrain, caves and biomes.

## World Designer
- **World Shape:** endless continents, a **Designed Area** up to 65,536 blocks across with normal terrain beyond it, or an **Island Map** surrounded by ocean.
- **Layout:** number and size of continents, ocean between them, coastline detail, islands and lakes. **Reroll Layout** picks a new arrangement.
- **Mountains:** number of ranges, their length and width, highland plateaus and hilliness.

## Advanced Sliders
Choose the **Classic** shape to adjust vanilla's generation directly. At **Vanilla**, every slider leaves generation unchanged.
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
2. Pick a world shape or preset, adjust the settings and check the preview.
3. Select **Done**, then create the world.

Each world keeps its own settings. Only the Overworld changes; the Nether and End stay vanilla.

**Requires NeoForge.** One JAR covers Minecraft 1.21–1.21.11, with separate JARs for 26.1.2, 26.2 and 26.3.

## Important
Works best with vanilla Overworld generation. Other mods or data packs that change it may conflict, and extreme settings can produce unusual terrain, so check the preview first.
