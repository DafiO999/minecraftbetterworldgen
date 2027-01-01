package com.dafifi.betterworldgen;

import com.dafifi.betterworldgen.compat.Compat;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
//#if MC >= 1.20.5
import net.minecraft.world.level.chunk.status.ChunkStatus;
//#else
//$$ import net.minecraft.world.level.chunk.ChunkStatus;
//#endif
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import com.dafifi.betterworldgen.worldgen.PreviewSampler;
import org.spongepowered.asm.mixin.MixinEnvironment;

/**
 * Development check, enabled with {@code -Dbetterworldgen.selftest=true}: forces every mixin to apply, measures the
 * generated Overworld (land share, heights, landmasses, biomes, spawn, chunk speed), logs {@code BWG-SELFTEST} lines and
 * stops the server.
 *
 * <p>If {@code config/betterworldgen/selftest.json} lists scenarios ({@code [{"name":..., "preset":..., "settings":{...}}]}),
 * each one is measured too (only its spawn with {@code "spawn_only": true}), through its own noise router built in
 * memory exactly like the world preview does. That checks many layouts in one server start. Used by
 * scripts/smoke-test.sh and scripts/design-test.sh.
 */
public final class SelfTest {
    private static final int GRID = 48;
    private static final int SPACING = 96;
    private static final int SCENARIO_THREADS = 4;
    /** How many quarts a stored biome may lie from its place. Minecraft 26.4 stores each block's biome, with uneven borders. */
    //#if MC >= 26.4
    //$$ private static final int BIOME_BORDER = 1;
    //#else
    private static final int BIOME_BORDER = 0;
    //#endif

    private SelfTest() {}

    static void runOnServer(MinecraftServer server) {
        try {
            try {
                MixinEnvironment.getCurrentEnvironment().audit();
                log("mixins", "applied");
            } catch (RuntimeException | Error exception) {
                // Other mods installed for compatibility checks may ship client-only mixins that cannot load on a
                // dedicated server. Report it and carry on: this mod's own mixins fail on load if their targets change.
                log("mixins", "audit_failed " + exception.getMessage());
            }
            ServerLevel level = server.overworld();
            ChunkGenerator generator = level.getChunkSource().getGenerator();
            GenerationConfig config = WorldgenRuntime.active().config();
            log("config", config.summary());
            log("hooks", Boolean.toString(WorldgenRuntime.overworldHooksApplied()));
            //#if MC >= 26.3
            //$$ log("climate_hooks", "overworld=" + climateHooks(generator) + " nether=" + climateHooks(server.getLevel(Level.NETHER)
                //$$ .getChunkSource().getGenerator()));
            //#endif
            ColumnSource world = worldColumns(level, generator);
            log("world", measure(world, config));
            checkPreviewMatchesWorld(server, generator, world, config);
            checkNetherIsVanilla(server);

            BlockPos spawn = Compat.spawnPos(level);
            int spawnHeight = generator.getFirstFreeHeight(spawn.getX(), spawn.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, level,
                level.getChunkSource().randomState());
            log("spawn", spawn.getX() + "," + spawn.getZ() + " floor=" + spawnHeight + (spawnHeight >= 62 ? " land" : " water"));

            long start = System.nanoTime();
            for (int cx = 40; cx < 42; cx++) {
                for (int cz = 40; cz < 42; cz++) level.getChunk(cx, cz);
            }
            log("chunk_ms", String.format(Locale.ROOT, "%.1f", (System.nanoTime() - start) / 1e6 / 4));
            checkChunkBiomes(level, generator, config);

            runScenarios(server, level, generator);
            log("result", "ok");
        } catch (Throwable throwable) {
            BetterWorldGeneration.LOGGER.error("BWG-SELFTEST result=failed", throwable);
        } finally {
            server.halt(false);
        }
    }

    private static void runScenarios(MinecraftServer server, ServerLevel level, ChunkGenerator generator) throws Exception {
        Path file = ServerSettings.file().resolveSibling("selftest.json");
        if (!Files.isRegularFile(file) || !(generator instanceof NoiseBasedChunkGenerator noise)) return;
        JsonArray scenarios = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonArray();
        // A few at a time: each scenario has its own sampler, and samplers work on any thread. Scenarios with seeds of
        // their own run one by one, because biome mods keep one seed for all samplers (see LateBiomes).
        boolean ownSeeds = false;
        for (JsonElement element : scenarios) ownSeeds |= element.getAsJsonObject().has("seed");
        java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newFixedThreadPool(ownSeeds ? 1 : SCENARIO_THREADS);
        try {
            java.util.List<java.util.concurrent.Future<String>> results = new java.util.ArrayList<>();
            for (JsonElement element : scenarios) {
                JsonObject scenario = element.getAsJsonObject();
                results.add(pool.submit(() -> runScenario(server, noise, scenario)));
            }
            for (int i = 0; i < results.size(); i++) {
                log("scenario " + scenarios.get(i).getAsJsonObject().get("name").getAsString(), results.get(i).get());
            }
        } finally {
            pool.shutdownNow();
        }
    }

    /** The world spawn and how much of the area Minecraft searches for safe ground around it is above the sea. */
    private static String spawnGround(PreviewSampler sampler) {
        BlockPos spawn = sampler.spawn();
        int dry = 0;
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                if (sampler.column(spawn.getX() + dx * 16, spawn.getZ() + dz * 16).height() > sampler.seaLevel()) dry++;
            }
        }
        return String.format(Locale.ROOT, "spawn=%d,%d spawn_land=%.2f", spawn.getX(), spawn.getZ(), dry / 121.0);
    }

    /** Measures one scenario through the preview's own sampler: what a player would see on the Create World map. */
    private static String runScenario(MinecraftServer server, NoiseBasedChunkGenerator generator, JsonObject scenario) {
        long seed = scenario.has("seed") ? scenario.get("seed").getAsLong() : Compat.seed(server);
        GenerationConfig config = ServerSettings.parse(scenario);
        long start = System.nanoTime();
        PreviewSampler sampler = PreviewSampler.create(generator, server.registryAccess(), config, seed);
        String result = spawnGround(sampler);
        if (!scenario.has("spawn_only")) result = measure((x, z) -> sampler.column(x, z), config) + " " + result;
        return result + String.format(Locale.ROOT, " ms=%d", (System.nanoTime() - start) / 1_000_000);
    }

    @FunctionalInterface
    private interface ColumnSource {
        PreviewSampler.Column column(int x, int z);
    }

    /** Columns of the running world, from its own generator and noise router. */
    private static ColumnSource worldColumns(ServerLevel level, ChunkGenerator generator) {
        RandomState randomState = level.getChunkSource().randomState();
        Climate.Sampler climate = Compat.climateSampler(randomState);
        return (x, z) -> {
            int height = generator.getFirstFreeHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, randomState);
            Holder<Biome> biome = Compat.biomeAt(generator.getBiomeSource(), QuartPos.fromBlock(x),
                QuartPos.fromBlock(Math.max(height, generator.getSeaLevel())), QuartPos.fromBlock(z), climate);
            return new PreviewSampler.Column(height, Compat.biomeName(biome), biome.value().getBaseTemperature());
        };
    }

    /**
     * The Create World preview must show the world that is then generated. Samples the preview's sampler for this
     * world's seed and settings on another thread (like the preview does) and compares it column by column.
     */
    private static void checkPreviewMatchesWorld(MinecraftServer server, ChunkGenerator generator, ColumnSource world,
        GenerationConfig config) throws Exception {
        int spacing = spacing(config);
        int n = GRID / 2;
        PreviewSampler.Column[] preview = new PreviewSampler.Column[n * n];
        // In the Create World screen no world is running, so anything that falls back to the running world's settings
        // sees Vanilla. Reproduce that while the preview is built and sampled, on other threads like the real preview.
        WorldgenRuntime.State running = WorldgenRuntime.active();
        WorldgenRuntime.activate(GenerationConfig.VANILLA, 0L);
        java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            PreviewSampler sampler = pool.submit(() -> PreviewSampler.create(generator, server.registryAccess(), config,
                running.seed())).get();
            if (sampler == null) {
                log("preview_match", "unavailable");
                return;
            }
            java.util.List<java.util.concurrent.Future<?>> rows = new java.util.ArrayList<>();
            for (int i = 0; i < n; i++) {
                int row = i;
                rows.add(pool.submit(() -> {
                    for (int j = 0; j < n; j++) {
                        preview[row * n + j] = sampler.column((row * 2 - GRID / 2) * spacing, (j * 2 - GRID / 2) * spacing);
                    }
                }));
            }
            for (java.util.concurrent.Future<?> future : rows) future.get();
        } finally {
            pool.shutdown();
            WorldgenRuntime.activate(running.config(), running.seed());
            WorldgenRuntime.markOverworldHooksApplied();
        }
        int heightMismatches = 0;
        int biomeMismatches = 0;
        String example = "";
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                int x = (i * 2 - GRID / 2) * spacing;
                int z = (j * 2 - GRID / 2) * spacing;
                PreviewSampler.Column actual = world.column(x, z);
                PreviewSampler.Column shown = preview[i * n + j];
                boolean height = shown.height() != actual.height();
                boolean biome = !shown.biome().equals(actual.biome());
                if (height) heightMismatches++;
                if (biome) biomeMismatches++;
                if (example.isEmpty() && (height || biome)) {
                    example = String.format(Locale.ROOT, " first=%d,%d preview=%d/%s world=%d/%s", x, z, shown.height(),
                        shown.biome(), actual.height(), actual.biome());
                }
            }
        }
        log("preview_match", String.format(Locale.ROOT, "%s columns=%d height_mismatches=%d biome_mismatches=%d%s",
            heightMismatches == 0 && biomeMismatches == 0 ? "ok" : "MISMATCH", n * n, heightMismatches, biomeMismatches, example));
    }

    /**
     * Generated chunks must store the biomes the settings ask for, which the preview, the world spawn search and
     * {@code /locate} read from the world's climate sampler. Chunks are filled through a sampler of their own, so this
     * reads the biomes back from chunks generated across the measured area.
     */
    private static void checkChunkBiomes(ServerLevel level, ChunkGenerator generator, GenerationConfig config) {
        Climate.Sampler climate = Compat.climateSampler(level.getChunkSource().randomState());
        int bottom = QuartPos.fromBlock(generator.getMinY());
        int top = bottom + QuartPos.fromBlock(generator.getGenDepth());
        int step = SectionPos.blockToSectionCoord(spacing(config) * GRID / 3);
        int samples = 0;
        int mismatches = 0;
        String example = "";
        for (int i = 0; i < 9; i++) {
            int chunkX = (i / 3 - 1) * step;
            int chunkZ = (i % 3 - 1) * step;
            ChunkAccess chunk = level.getChunk(chunkX, chunkZ, ChunkStatus.BIOMES);
            for (int y = bottom; y < top; y++) {
                for (int column = 0; column < 16; column++) {
                    int x = QuartPos.fromSection(chunkX) + column / 4;
                    int z = QuartPos.fromSection(chunkZ) + column % 4;
                    String stored = Compat.biomeName(Compat.storedBiome(chunk, x, y, z));
                    String expected = Compat.biomeName(Compat.biomeAt(generator.getBiomeSource(), x, y, z, climate));
                    samples++;
                    if (stored.equals(expected) || isBesideBiome(generator, climate, x, y, z, stored)) continue;
                    mismatches++;
                    if (example.isEmpty()) {
                        example = String.format(Locale.ROOT, " first=%d,%d,%d stored=%s expected=%s", QuartPos.toBlock(x),
                            QuartPos.toBlock(y), QuartPos.toBlock(z), stored, expected);
                    }
                }
            }
        }
        // Worlds of older mod versions keep the biomes their chunks already have, which don't follow the settings.
        boolean older = config.algorithm() < GenerationConfig.ALGORITHM_CHUNK_BIOMES;
        log("chunk_biomes", String.format(Locale.ROOT, "%s samples=%d mismatches=%d%s", mismatches == 0 ? "ok"
            : older ? "kept_from_older_version" : "MISMATCH", samples, mismatches, example));
    }

    /** Whether {@code biome} belongs within {@link #BIOME_BORDER} quarts of a quart position. */
    private static boolean isBesideBiome(ChunkGenerator generator, Climate.Sampler climate, int x, int y, int z, String biome) {
        for (int dx = -BIOME_BORDER; dx <= BIOME_BORDER; dx++) {
            for (int dy = -BIOME_BORDER; dy <= BIOME_BORDER; dy++) {
                for (int dz = -BIOME_BORDER; dz <= BIOME_BORDER; dz++) {
                    if (biome.equals(Compat.biomeName(Compat.biomeAt(generator.getBiomeSource(), x + dx, y + dy, z + dz, climate)))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    //#if MC >= 26.3
    //$$ /** Whether the climate controls apply to a generator's noise router. */
    //$$ private static boolean climateHooks(ChunkGenerator generator) {
        //$$ return generator instanceof NoiseBasedChunkGenerator noise
            //$$ && com.dafifi.betterworldgen.worldgen.OverworldHooks.hasOverworldClimate(noise.generatorSettings().value().noiseRouter());
    //$$ }
    //#endif

    /**
     * Only the Overworld may change. Compares the running Nether's biomes with the biomes a Vanilla noise router of the
     * same seed places there, sampled at several heights.
     */
    private static void checkNetherIsVanilla(MinecraftServer server) {
        ServerLevel nether = server.getLevel(Level.NETHER);
        if (nether == null || !(nether.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator generator)) {
            log("nether_match", "unavailable");
            return;
        }
        Climate.Sampler world = Compat.climateSampler(nether.getChunkSource().randomState());
        RandomState vanillaState;
        WorldgenRuntime.State previous = WorldgenRuntime.threadOverride();
        WorldgenRuntime.setThreadOverride(WorldgenRuntime.State.VANILLA);
        try {
            vanillaState = Compat.createRandomState(generator.generatorSettings().value(), server.registryAccess(), Compat.seed(server));
        } finally {
            WorldgenRuntime.setThreadOverride(previous);
        }
        Climate.Sampler vanilla = Compat.climateSampler(vanillaState);
        int columns = 0;
        int mismatches = 0;
        String example = "";
        for (int gx = 0; gx < GRID; gx++) {
            for (int gz = 0; gz < GRID; gz++) {
                int x = QuartPos.fromBlock((gx - GRID / 2) * SPACING / 2);
                int z = QuartPos.fromBlock((gz - GRID / 2) * SPACING / 2);
                int y = QuartPos.fromBlock(16 + (gx + gz) % 6 * 16);
                String actual = Compat.biomeName(Compat.biomeAt(generator.getBiomeSource(), x, y, z, world));
                String expected = Compat.biomeName(Compat.biomeAt(generator.getBiomeSource(), x, y, z, vanilla));
                columns++;
                if (!actual.equals(expected)) {
                    mismatches++;
                    if (example.isEmpty()) {
                        example = String.format(Locale.ROOT, " first=%d,%d world=%s vanilla=%s", QuartPos.toBlock(x),
                            QuartPos.toBlock(z), actual, expected);
                    }
                }
            }
        }
        log("nether_match", String.format(Locale.ROOT, "%s columns=%d biome_mismatches=%d%s", mismatches == 0 ? "ok" : "MISMATCH",
            columns, mismatches, example));
    }

    private static int spacing(GenerationConfig config) {
        return config.isDesigned() && config.worldShape() != WorldgenSetting.SHAPE_ENDLESS
            ? (int) Math.ceil(config.get(WorldgenSetting.WORLD_SIZE) * 1.1 / GRID) : SPACING;
    }

    /** Samples a grid of columns: land share, mean height, share of land above Y=120, landmass count and top biomes. */
    private static String measure(ColumnSource source, GenerationConfig config) {
        // Designed areas are measured across the whole area; otherwise a fixed 4.6k-block window.
        int spacing = spacing(config);
        boolean[][] landGrid = new boolean[GRID][GRID];
        int land = 0;
        int mountains = 0;
        // Biomes that contradict the terrain under them: an ocean biome on dry land, or a land biome on a deep seabed.
        // Vanilla has a few of each (islands, deep lakes); many more mean biomes and terrain follow different layouts.
        int oceanOnLand = 0;
        int landInSea = 0;
        // Biomes added by other mods (any namespace but minecraft): their share of land columns and how many kinds.
        int modLand = 0;
        java.util.Set<String> modKinds = new java.util.HashSet<>();
        double sum = 0;
        Map<String, Integer> biomes = new HashMap<>();
        for (int gx = 0; gx < GRID; gx++) {
            for (int gz = 0; gz < GRID; gz++) {
                int x = (gx - GRID / 2) * spacing;
                int z = (gz - GRID / 2) * spacing;
                PreviewSampler.Column column = source.column(x, z);
                int height = column.height();
                String name = column.biome();
                boolean isLand = height >= 63 || name.contains("river");
                boolean oceanBiome = name.contains("ocean");
                if (oceanBiome && height >= 66) oceanOnLand++;
                if (!oceanBiome && !name.contains("river") && height <= 50) landInSea++;
                boolean modBiome = !name.startsWith("minecraft:");
                if (modBiome) modKinds.add(name);
                if (modBiome && isLand) modLand++;
                if (isLand) land++;
                if (height >= 120) mountains++;
                landGrid[gx][gz] = isLand;
                sum += height;
                biomes.merge(name.substring(name.indexOf(':') + 1), 1, Integer::sum);
            }
        }
        StringBuilder top = new StringBuilder();
        biomes.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(4)
            .forEach(entry -> top.append(entry.getKey()).append(':').append(entry.getValue()).append(','));
        return String.format(Locale.ROOT,
            "land=%.3f mean=%.1f mountains=%.3f landmasses=%d grid=%d ocean_on_land=%d land_in_sea=%d mod_land=%.3f mod_kinds=%d biomes=%s",
            land / (double) (GRID * GRID), sum / (GRID * GRID), mountains / (double) Math.max(1, land),
            landmasses(landGrid, 4), spacing, oceanOnLand, landInSea, modLand / (double) Math.max(1, land), modKinds.size(), top);
    }

    /** Separate land regions of at least {@code minimum} grid cells (4-connected). */
    private static int landmasses(boolean[][] land, int minimum) {
        int n = land.length;
        boolean[][] seen = new boolean[n][n];
        int count = 0;
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if (!land[i][j] || seen[i][j]) continue;
                int size = 0;
                seen[i][j] = true;
                queue.add(new int[] {i, j});
                while (!queue.isEmpty()) {
                    int[] p = queue.poll();
                    size++;
                    for (int[] q : new int[][] {{p[0] + 1, p[1]}, {p[0] - 1, p[1]}, {p[0], p[1] + 1}, {p[0], p[1] - 1}}) {
                        if (q[0] < 0 || q[1] < 0 || q[0] >= n || q[1] >= n || seen[q[0]][q[1]] || !land[q[0]][q[1]]) continue;
                        seen[q[0]][q[1]] = true;
                        queue.add(q);
                    }
                }
                if (size >= minimum) count++;
            }
        }
        return count;
    }

    private static void log(String key, String value) {
        BetterWorldGeneration.LOGGER.info("BWG-SELFTEST {}={}", key, value);
    }
}
