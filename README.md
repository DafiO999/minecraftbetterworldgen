# Better World Generation

Better World Generation is a NeoForge mod that adds seed-based world generation controls to Minecraft's **Create World** screen.

Design a world's layout, check it on a live map of the real terrain, and generate it. The player chooses how many continents there are and how big they are, how many mountain ranges each one has and how long they are, how many islands and lakes, and how big the world is. The mod turns those choices into a layout plan for the seed. The plan drives vanilla's own large-scale terrain inputs, continentalness and erosion. Vanilla then generates the actual world from them: terrain shape, caves, rivers, surface and biomes. Planned mountain ranges become real vanilla mountains, and the land between them stays ordinary plains, forests and hills.

The **Advanced** tabs keep direct adjustments of vanilla's noise. In a **Classic** world, which has no layout plan, they are the only controls. Every Advanced control has an exact **Vanilla** value, and a Classic world with everything at Vanilla generates exactly like vanilla.

## Supported versions

| Jar | Minecraft | Java |
|---|---|---|
| `betterworldgen-<version>+mc1.21.x.jar` | every 1.21 release: 1.21 – 1.21.11 | 21 |
| `betterworldgen-<version>+mc26.1.2.jar` | 26.1.2 only | 25 |
| `betterworldgen-<version>+mc26.2.jar` | 26.2 only | 25 |
| `betterworldgen-<version>+mc26.3.jar` | 26.3 only | 25 |

These four jars are the only release files. Each one declares exactly the Minecraft versions above, so NeoForge refuses to load it on any other version.

One jar covers all of 1.21.x. The build checks this: compiled against each 1.21 version, the mod's classes are byte-for-byte identical. 26.1, 26.2 and 26.3 each changed Minecraft's density function API itself, so each needs its own jar.

## Features

### World designer
- **World shape:**
  - **Endless:** the layout keeps going forever.
  - **Designed area:** 2k–32k blocks across; normal generation continues outside it.
  - **Island map:** the designed area surrounded by endless ocean.
  - **Classic:** noise adjustments only.
- **World layout:** world size, number of continents, continent size, ocean between continents (Endless), coastline detail, islands, lakes, and **Reroll Layout** for a new arrangement with the same options.
- **Mountains:** mountain ranges per continent, range length and width, highlands (plateaus) and hilliness.
- Designer presets: Pangaea, Continents, Island Map, Island Chains.

### Advanced (noise adjustments)
- **Land & Water:** ocean amount, continent size, ocean depth, beach width, river frequency, river width
- **Terrain:** mountain amount, height and size, terrain roughness, erosion, peak ridges
- **Climate & Biomes:** temperature, humidity/dryness, climate region size
- A live **world preview** that shows the real biomes and heights for the seed and settings, with zoom
- Type exact values next to each slider
- Ocean amount, continent size, mountain amount and mountain size are decided by the layout plan in a designed world, so their sliders are disabled there.

### Everywhere
- Reset, randomize, 15 built-in presets, named presets, and a default preset for new worlds
- **Share codes** (`BWG2.…`, older `BWG1.` codes still work): copy and paste settings between players
- `/betterworldgen info` shows a running world's settings and its share code
- **Dedicated servers:** `config/betterworldgen/server.json` sets the generation of worlds the server creates
- Per-world settings saved in `level.dat`. Only the Overworld changes; the Nether and End are untouched.
- Translations: English, German, Spanish, French, Brazilian Portuguese, Russian and Simplified Chinese

Open **Create New World**, select the **World** tab, then **World Generation...** below **Bonus Chest**.

### Dedicated servers

On first start the server writes `config/betterworldgen/server.json` with a list of every setting and its range. Set `preset` to a built-in preset id (`archipelago`, `alpine`, …) or a share code, and optionally override single values in `settings`. Only newly created worlds use this file. Existing worlds keep the settings saved in their `level.dat`.

### Worlds created with 1.0.x

Worlds created with mod version 1.0.x save algorithm version 1 and keep generating new chunks exactly as before, so no seams appear. New worlds use algorithm 2, which fixes the following:

- Ocean Amount and Continent Size flattened terrain continentalness (the scaled noise was never seeded).
- Terrain Roughness below 100% made chunk generation many times slower.
- Lowering mountains created inland seas, and mountain biomes did not match mountain terrain.

Minecraft 26.3 replaced the noise system algorithm 1 depended on, so there such worlds continue with algorithm 2 (a warning is logged).

## Development

Requirements: Java 21 and 25 (Gradle downloads missing toolchains). The Gradle wrapper is included.

The shared sources live in `src/`. Every directory in `versions/` is one Minecraft target with its own `gradle.properties` (Minecraft and NeoForge version). Code that differs between versions uses preprocessor blocks:

```java
//#if MC >= 1.21.5
//$$ newApiCall();
//#else
oldApiCall();
//#endif
```

Each build preprocesses a copy of `src/` for its own target. Prefer keeping these blocks inside `compat/Compat.java` and `client/BaseScreen.java`.

```bash
./gradlew build
```

```bash
./gradlew releaseJars
```

```bash
./gradlew :1.21.1:runClient
```

```bash
./gradlew :26.3:activate
```

`build` compiles and tests every target and verifies the shared jars. `releaseJars` copies the released jars to `build/release/`. `activate` rewrites `src/` so your IDE shows that version's code (then reload Gradle).

`scripts/smoke-test.sh <minecraft-version> [preset-or-share-code]` starts a real dedicated server, generates a world, and prints measurements (land share, heights, biomes, spawn, chunk time).

### How the designer works

`worldgen/WorldPlan.java` places the planned features from the seed and the options:
- continents and islands as domain-warped blobs
- lakes and highlands
- mountain ranges as bent polylines

For any column it returns how far inland the column is, and whether it lies on a range spine, in the foothill belt or in a highland. `NoiseAxisFunction` uses that to replace the large-scale part of vanilla's continentalness and erosion, keeping some of vanilla's own variation for detail. Outside the ranges erosion stays above vanilla's mountain band, so vanilla does not raise mountains there. Because biomes read the same values, mountain biomes appear on the planned ranges.

### Adding a setting

1. Add a constant to `WorldgenSetting` with a new, never reused share `code`.
2. Add its name and tooltip to `en_us.json` and the other language files (a test checks they match).
3. Read it in the generation code, usually a transform in `worldgen/NoiseTransforms.java`.

Saving, presets, share codes, sliders, typed values and randomization all pick it up automatically.

### Adding a Minecraft version

1. Create `versions/<version>/gradle.properties` with `minecraft_version`, `neo_version` and `java_version`.
2. Run `./gradlew :<version>:compileJava` and fix the differences with `//#if` blocks.
3. If its classes match an existing jar, set `jar_from=<that version>` and widen that jar's `minecraft_version_range`. `./gradlew check` verifies the claim. Otherwise set `release=true` and give it its own range.
4. Run `scripts/smoke-test.sh <version> highlands`.

## License

MIT
