# Better World Generation

Shape the character of your Minecraft worlds directly from the **Create World** screen.

Better World Generation expands vanilla world creation with simple sliders for oceans, continents, mountains, terrain, and climate. It does not replace Minecraft's procedural generator or create fixed maps. Your world remains completely seed-based—your settings only influence what kinds of terrain and biomes are more likely to appear.

Leave every slider at **Vanilla** and world generation remains unchanged.

## Land & Water

- **Ocean Amount** — create land-heavy worlds or worlds dominated by water.
- **Continent Size** — choose between small scattered landmasses and broad continents.
- **Ocean Depth** — make ocean floors generally shallower or deeper.
- **Beach Width** — wider or narrower sandy shores.
- **River Frequency** and **River Width** — more, fewer, wider or narrower rivers and valleys.

## Terrain

- **Mountain Amount** — control how frequently mountainous regions appear.
- **Mountain Height** — adjust the typical height of mountain ranges.
- **Mountain Size** — change the horizontal scale of mountain regions.
- **Terrain Roughness** — produce smoother terrain or more rugged, cliff-heavy landscapes.
- **Erosion** — broad plains and swamps, or highlands and plateaus.
- **Peak Ridges** — more or fewer jagged peak ridges.

## Climate & Biomes

- **Temperature** — bias biome placement toward colder or hotter climates.
- **Humidity / Dryness** — favor wet, lush regions or dry biomes.
- **Climate Region Size** — control how large climate and biome regions tend to be.

## Presets and Tools

- Reset every option to Vanilla at any time.
- Randomize all generation settings for a surprise world.
- Save and load your own named presets.
- Set any saved preset as the automatic default for newly opened Create World screens.
- Type exact values next to each slider.
- Choose from built-in presets including **Supercontinent**, **Archipelago**, **Alpine World**, **Great Ranges**, **Flatlands**, **Desert World**, **Frozen World**, **Lush World**, **Riverlands**, and **Highlands**.
- Preview sampled terrain heights and biomes for your seed and settings on a zoomable map.
- Share your settings with a short code (Copy Code / Paste Code).

## Servers

- Dedicated servers choose the generation of new worlds in `config/betterworldgen/server.json` (a preset name or share code, plus optional single values).
- `/betterworldgen info` shows a world's settings and its share code.

## Versions

Use the shared JAR for Minecraft 1.21–1.21.11 or the separate JAR for 26.1.2, 26.2, or 26.3. All files require NeoForge.

On Minecraft versions through 26.2, worlds created with Better World Generation 1.0.x keep their legacy generator. On 26.3, new chunks use the updated generator and may form seams along existing terrain.

## Per-World Generation

Every world stores its own Better World Generation settings. This allows different saves in the same installation to use completely different terrain styles.

The changes apply only to the **Overworld**. The Nether and End remain untouched, and the terrain controls are designed to preserve vanilla caves and aquifers.

## How to Use

1. Select **Create New World**.
2. Open the **World** tab.
3. Select **World Generation...** beneath the Bonus Chest option.
4. Adjust the sliders or select a preset.
5. Create the world normally.

If the preview is hidden, widen the game window or lower Minecraft’s GUI Scale.
