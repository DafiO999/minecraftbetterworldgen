<h1 align="center">Better World Generation</h1>

<p align="center">
  Design your Overworld from Minecraft's <b>Create New World</b> screen: plan continents, islands and mountain ranges, or tune vanilla's terrain and climate, and see a live map before you generate.
</p>

<p align="center">
  <a href="https://github.com/DafiO999/minecraftbetterworldgen/actions/workflows/build.yml"><img alt="Build" src="https://github.com/DafiO999/minecraftbetterworldgen/actions/workflows/build.yml/badge.svg"></a>
  <a href="https://www.curseforge.com/minecraft/mc-mods/better-world-generation"><img alt="CurseForge" src="https://img.shields.io/badge/CurseForge-download-F16436?logo=curseforge&logoColor=white"></a>
  <img alt="Minecraft 1.20.1 – 26.4" src="https://img.shields.io/badge/Minecraft-1.20.1%20%E2%80%93%2026.4-62B47A">
  <img alt="Fabric, Forge and NeoForge" src="https://img.shields.io/badge/loader-Fabric%20%7C%20Forge%20%7C%20NeoForge-E68C37">
  <a href="LICENSE"><img alt="License: MIT" src="https://img.shields.io/badge/license-MIT-blue"></a>
</p>

<p align="center">
  <img src="images/screenshots/snowbound-fjord.jpg" alt="A snow-capped cliff plateau above forested islands and a winding fjord" width="100%">
</p>

Your world stays seed-based. The mod doesn't paste in terrain: it steers the large-scale inputs vanilla already uses (continentalness and erosion), and Minecraft still builds the terrain, caves, rivers, surface and biomes from them. Planned mountain ranges become real vanilla mountains with mountain biomes, and the land between them stays ordinary plains, forests and hills.

<p align="center">
  <img src="images/screenshots/world-generation-screen.jpg" alt="The World Generation screen: cards of ready-made worlds with small maps, and a live map of five planned continents on the right" width="100%">
</p>

<table>
  <tr>
    <td><img src="images/screenshots/alpine-amphitheater.jpg" alt="A lake ringed by sheer snow-capped cliffs"></td>
    <td><img src="images/screenshots/badlands-reef.jpg" alt="A badlands island with terracotta cliffs, sand spits and turquoise shallows"></td>
  </tr>
  <tr>
    <td><img src="images/screenshots/jungle-island-chain.jpg" alt="Jungle islands around a shallow lagoon"></td>
    <td><img src="images/screenshots/needle-cliff-islands.jpg" alt="Sheer stone sea stacks rising out of the ocean"></td>
  </tr>
  <tr>
    <td><img src="images/screenshots/river-around-the-mesa.jpg" alt="Rivers winding between badlands mesas, seen from above"></td>
    <td><img src="images/screenshots/emerald-narrows.jpg" alt="A river winding through a forested valley between cliffs"></td>
  </tr>
</table>

## Features

### Ready-made worlds
- 28 presets, from Pangaea and Survival Island to Great Divide, Wetlands and Biome Patchwork. Each card shows a small map of what it makes of **your** seed.
- The screen opens when you press **Create New World**: pick a card and create the world. You can turn this off on the screen, and it stays away once you set a default preset.
- Use a preset as it is, or as a start for your own settings. Trying another preset never loses what you set up yourself: **My Own Mix** brings it back.

### World designer
- **Layout:** who decides where land and oceans go.
  - **Natural:** Minecraft places the land, tuned on the pages below.
  - **Endless:** your planned continents repeat forever.
  - **Region:** your continents fill a square 1,024 to 65,536 blocks across, with normal land outside it.
  - **Island map:** the same square surrounded by endless ocean.
- **Planned layouts:** world size, number and size of continents (up to 32), the ocean between them, coastline detail, islands and lakes. **Reroll** picks a new arrangement with the same options.
- **Mountains:** up to 20 ranges per continent, their length and width, highland plateaus and hilliness. Natural worlds can add these planned ranges on top of Minecraft's own mountains.

### Minecraft's own land
- **Land & Water:** ocean amount, continent size, ocean depth, beach width, river frequency and width.
- **Terrain:** mountain amount, height and size, roughness, erosion, peak ridges.
- **Climate & Biomes:** temperature, humidity, biome size.

Every one of these controls has an exact **Vanilla** value. A Natural world with everything at Vanilla generates exactly like vanilla.

### Preview and tools
- A live, zoomable map of the real terrain and biomes for your seed. It shows a rough map almost instantly, then fills in detail outward from spawn.
- Each setting has a card with a short explanation and a small picture of what its value does. Gold marks settings you've changed.
- **Search** finds presets and settings by name.
- The screen adapts to any window size and GUI scale, down to 320×240.
- **My Presets** keeps your own named presets and a default preset for new worlds. **Reset Page** and **Randomize** start over or surprise you.
- **Share codes** (`BWG2.…`) to copy settings between players. Older `BWG1.` codes still work.
- `/betterworldgen info` shows a running world's settings and its share code.
- Translations: English, German, Spanish, French, Brazilian Portuguese, Russian and Simplified Chinese.

Settings are saved per world in `level.dat`. Only the Overworld changes; the Nether and End stay vanilla.

## Download

Get the mod from [CurseForge](https://www.curseforge.com/minecraft/mc-mods/better-world-generation/files/all) or from this repository's [Releases](https://github.com/DafiO999/minecraftbetterworldgen/releases). Pick the jar for your Minecraft version and mod loader: [Fabric](https://fabricmc.net/), [Forge](https://files.minecraftforge.net/) or [NeoForge](https://neoforged.net/).

| Minecraft | Fabric | Forge | NeoForge | Java |
|---|:---:|:---:|:---:|:---:|
| 1.20.1 | ✓ | ✓ | | 17 |
| 1.21.1 | ✓ | ✓ | ✓ | 21 |
| 26.1.2 | ✓ | ✓ | ✓ | 25 |
| 26.2 | ✓ | ✓ | ✓ | 25 |
| 26.3 | ✓ | ✓ | ✓ | 25 |
| 26.4 | ✓ | ✓ | ✓ | 25 |

Every jar is for one Minecraft version and one mod loader. Jars are named `betterworldgen-<version>+mc<minecraft>-<loader>.jar`, for example `betterworldgen-<version>+mc26.4-fabric.jar`. Each declares exactly its Minecraft version, so the mod loader refuses to load it on any other.

The Fabric jars need [Fabric API](https://modrinth.com/mod/fabric-api).

Minecraft 1.21 and 1.21.2 to 1.21.11 are supported up to Better World Generation 1.4.0, by its NeoForge jar.

## Usage

1. Press **Create New World** as usual. The World Generation screen opens before the world is created.
2. Pick a ready-made world, or adjust the settings on the other pages, and check the preview.
3. Press **Create New World** again.

You can also open the screen earlier: on the **World** tab, select **World Generation…** below **Bonus Chest**.

Extreme settings can produce unusual terrain, so check the preview first.

### Dedicated servers

On first start the server writes `config/betterworldgen/server.json`, which lists every setting and its range. Set `preset` to a built-in preset id or a share code, and optionally override single values in `settings`:

```json
{
  "preset": "archipelago",
  "settings": {
    "river_frequency": 2.0
  }
}
```

Built-in preset ids: `vanilla`, `continents`, `pangaea`, `twin_continents`, `endless_continents`, `island_map`, `survival_island`, `island_chains`, `fjordlands`, `lake_country`, `supercontinent`, `archipelago`, `alpine`, `great_ranges`, `great_divide`, `highlands`, `tablelands`, `rolling_hills`, `flatlands`, `riverlands`, `wetlands`, `tropical_coast`, `lush_world`, `desert_world`, `savanna_world`, `frozen_world`, `grand_biomes`, `biome_patchwork`.

Only newly created worlds read this file. Existing worlds keep the settings saved in their `level.dat`.

### Worlds created with older versions

A world keeps the generation of the mod version that created it, so new chunks always line up with explored land:

- **1.1.0 to 1.5.3, before Minecraft 26.3:** biomes in new chunks don't follow the layout and climate settings, so ocean biomes can appear on land and forests on the seabed. New worlds get matching biomes.
- **1.1.0 to 1.5.2:** Endless, Region and Island map layouts and planned mountains keep their arrangement, including the straight edges and the ocean at spawn that some of them had. New worlds don't have those.
- **1.0.x:** these worlds keep their original algorithm. New worlds use the current one, which fixes flattened continentalness, slow chunk generation at low roughness and inland seas from lowered mountains. Minecraft 26.3 removed the noise system the old algorithm depended on, so from 26.3 on those worlds switch to the 1.1.0 algorithm and a warning is logged.

## Compatibility

Better World Generation works in single player and on dedicated servers. It changes only the Overworld; the Nether and the End stay vanilla. It works alongside other world generation mods instead of replacing them, on the Minecraft versions and loaders those mods support:

| Mod | What Better World Generation changes |
|---|---|
| Terralith | Layout, terrain and climate. Terralith's biomes, its craters and calderas included, fill your layout. |
| Biomes O' Plenty and other TerraBlender biome mods, Regions Unexplored | Everything; their biomes follow your layout and climate. |
| Tectonic | Layout, mountain ranges, land and river settings, roughness and climate. Tectonic keeps its own ocean depth, mountain height and peaks. |

With Tectonic installed, an **Other Mods** page lets you choose for each world how the two combine:

- *Follow Layout* (default) builds Tectonic's land, mountains and rivers on your layout and settings.
- *Tectonic's Terrain* keeps Tectonic's own land. Then only roughness, beach width and climate apply, and the other settings are greyed out.

Worlds created before this option keep Tectonic's own terrain, so no seams appear. On a dedicated server, set `tectonic_terrain` in `server.json` to `0` (follow layout) or `1` (Tectonic's terrain).

Mods that replace the Overworld in other ways may ignore some settings. The preview always shows what will generate.

## Building from source

You need Java 17, 21 and 25; Gradle downloads missing toolchains. The Gradle wrapper is included.

```bash
./gradlew build
```

```bash
./gradlew releaseJars
```

```bash
./gradlew :26.3-fabric:runClient
```

`build` compiles and tests every target. `releaseJars` copies one jar per target to `build/release/`.

### Project layout

- `src/main/` holds the code shared by every loader. It reaches the loader only through `platform/Platform.java`.
- `src/loader/<loader>/` holds each loader's entry point (`java/`) and mod metadata (`templates/`).
- Code that differs between Minecraft versions or loaders uses preprocessor blocks, kept mostly in `compat/Compat.java` and `client/BaseScreen.java`:

  ```java
  //#if MC >= 1.21.5 && LOADER != forge
  //$$ newApiCall();
  //#else
  oldApiCall();
  //#endif
  ```

- `versions/<minecraft>-<loader>/gradle.properties` defines one target and one jar: Minecraft, loader and Java versions. Each build preprocesses its own copy of `src/`.
- `./gradlew :<target>:activate` rewrites `src/` for that target so your IDE shows its code; reload Gradle afterwards.
- `buildSrc/` contains the preprocessor.

### How the designer works

`worldgen/WorldPlan.java` places the planned features from the seed and the options: continents and islands as domain-warped blobs, lakes and highlands, and mountain ranges as bent polylines. For any column it reports how far inland it is and whether it lies on a range spine, in the foothills or in a highland.

`NoiseAxisFunction` uses that to replace the large-scale part of vanilla's continentalness and erosion, keeping some of vanilla's own variation for detail. Outside the ranges erosion stays above vanilla's mountain band, so vanilla doesn't raise mountains there. Biomes read the same values, so mountain biomes appear on the planned ranges.

### Testing

- `scripts/smoke-test.sh <target> [preset-or-share-code]` starts a real dedicated server, generates a world and prints measurements: land share, heights, biomes, spawn and chunk time. It fails if generated chunks don't have the biomes the settings ask for.
- `scripts/design-test.sh <target[,target…]> [scenarios.json] [seed] [world-settings-json]` measures many designer scenarios in one server start and compares the Create World preview with the generated world column by column. A scenario can set its own `seed`, and `"spawn_only": true` measures only whether players start on land, which makes checking many seeds quick.
- `./gradlew :<target>:runClientSelftest` photographs every page of the World Generation screen, then creates a world through it and checks that it got the chosen preset.
- CI runs on every push to `main` and every pull request. Each target gets its own job, five at a time: build, unit tests and smoke test, plus design tests on the oldest and newest Minecraft version of each loader. A last job collects the jars and checks them. For `v*` tags it then publishes the jars on GitHub Releases and uploads them to CurseForge.
- `BWG_BUILD_ONLY=<target> ./gradlew …` includes just that target in the build, as each CI job does.

### Adding a setting

1. Add a constant to `WorldgenSetting` with a new share `code` that has never been used.
2. Add its name and tooltip to `en_us.json` and the other language files. A test checks they all match.
3. Read it in the generation code, usually as a transform in `worldgen/NoiseTransforms.java`.

Saving, presets, share codes, sliders, typed values and randomization pick it up automatically.

### Adding a Minecraft version or loader

1. Create `versions/<minecraft>-<loader>/gradle.properties` with `loader`, `minecraft_version`, `java_version` and the loader's own versions. Copy an existing target of the same loader.
2. Run `./gradlew :<target>:compileJava` and fix the differences with `//#if` blocks.
3. Run `scripts/smoke-test.sh <target> highlands`.
4. Add the jar to the Download table above.

## Contributing

Bug reports, translations and pull requests are welcome. Read [CONTRIBUTING.md](CONTRIBUTING.md) before you start, and report security problems as described in [SECURITY.md](SECURITY.md).

## Changelog

See [CHANGELOG.md](CHANGELOG.md).

## AI disclosure

The mod is developed with the help of AI tools. Every screenshot on this page was taken in the game.

## License

[MIT](LICENSE) © 2026 dafifi
