# Better World Generation

Better World Generation is a NeoForge 1.21.1 mod that adds seed-based world-generation controls to Minecraft's **Create World** screen.

The mod keeps vanilla's normal procedural generator and steers its statistical character. Every control has an exact **Vanilla** value; when all controls are Vanilla, the density and climate hooks return the original values unchanged.

## Features

- Ocean amount, continent size, and ocean depth
- Mountain amount, height, and horizontal size
- Terrain smoothing or extra ruggedness
- Temperature, humidity/dryness, and climate-region size
- Per-world settings persisted inside `level.dat`
- Reset, randomization, built-in presets, named user presets, and a default preset for new worlds
- A seed-based statistical preview in the settings screen
- Overworld-only changes; the Nether and End remain untouched

Open **Create New World**, select the **World** tab, then choose **World Generation...** beneath **Bonus Chest**. The settings are captured only when that world is created and are restored whenever its server starts.

## How generation is changed

The mod adjusts the Overworld's vanilla continentalness coordinates before its terrain splines run, which controls land/water balance and continent scale without disturbing caves or aquifers. A separate bounded density hook influences only ocean seabeds, mountain distribution, and surface roughness while retaining the world's seed. The Overworld multi-noise biome sampler is correspondingly biased for ocean, temperature, humidity, mountain, and region-size controls. No fixed terrain locations are stored.

Saved worlds store a `BetterWorldGeneration` compound in `level.dat`, so different worlds in the same installation can use different settings. Named reusable presets and the optional default preset for new worlds are stored in `config/betterworldgen/presets.json`.

## Development

Requirements: Java 21. The repository includes the Gradle wrapper.

```powershell
./gradlew.bat build
./gradlew.bat runClient
```

The built mod is written to `build/libs/betterworldgen-1.0.1.jar`.

## License

MIT
