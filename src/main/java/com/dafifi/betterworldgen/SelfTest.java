package com.dafifi.betterworldgen;

import com.dafifi.betterworldgen.compat.Compat;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import org.spongepowered.asm.mixin.MixinEnvironment;

/**
 * Development check, enabled with {@code -Dbetterworldgen.selftest=true}: forces every mixin to apply, measures the
 * generated Overworld (land share, heights, biomes, spawn, chunk generation speed), logs one {@code BWG-SELFTEST}
 * line per value and stops the server. Used by the automated per-version smoke tests.
 */
public final class SelfTest {
    private static final int GRID = 48;
    private static final int SPACING = 96;

    private SelfTest() {}

    static void runOnServer(MinecraftServer server) {
        try {
            MixinEnvironment.getCurrentEnvironment().audit();
            log("mixins", "applied");
            ServerLevel level = server.overworld();
            ChunkGenerator generator = level.getChunkSource().getGenerator();
            RandomState randomState = level.getChunkSource().randomState();
            Climate.Sampler climate = Compat.climateSampler(randomState);
            log("config", WorldgenRuntime.active().config().summary());
            log("hooks", Boolean.toString(WorldgenRuntime.overworldHooksApplied()));

            int land = 0;
            double sum = 0;
            double squares = 0;
            Map<String, Integer> biomes = new HashMap<>();
            for (int gx = 0; gx < GRID; gx++) {
                for (int gz = 0; gz < GRID; gz++) {
                    int x = (gx - GRID / 2) * SPACING;
                    int z = (gz - GRID / 2) * SPACING;
                    int height = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, randomState);
                    if (height >= 63) land++;
                    sum += height;
                    squares += (double) height * height;
                    Holder<Biome> biome = Compat.biomeAt(generator.getBiomeSource(), QuartPos.fromBlock(x),
                        QuartPos.fromBlock(Math.max(height, 63)), QuartPos.fromBlock(z), climate);
                    biomes.merge(Compat.biomeName(biome), 1, Integer::sum);
                }
            }
            int samples = GRID * GRID;
            double mean = sum / samples;
            log("land_fraction", String.format(Locale.ROOT, "%.3f", land / (double) samples));
            log("height_mean", String.format(Locale.ROOT, "%.1f", mean));
            log("height_stddev", String.format(Locale.ROOT, "%.1f", Math.sqrt(Math.max(0, squares / samples - mean * mean))));
            StringBuilder top = new StringBuilder();
            biomes.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(10)
                .forEach(entry -> top.append(entry.getKey()).append('=').append(entry.getValue()).append(' '));
            log("biomes", top.toString().trim());

            BlockPos spawn = Compat.spawnPos(level);
            int spawnHeight = generator.getBaseHeight(spawn.getX(), spawn.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, level, randomState);
            log("spawn", spawn.getX() + "," + spawn.getZ() + " floor=" + spawnHeight + (spawnHeight >= 62 ? " land" : " water"));

            long start = System.nanoTime();
            int chunks = 0;
            for (int cx = 40; cx < 42; cx++) {
                for (int cz = 40; cz < 42; cz++) {
                    level.getChunk(cx, cz);
                    chunks++;
                }
            }
            log("chunk_ms", String.format(Locale.ROOT, "%.1f", (System.nanoTime() - start) / 1e6 / chunks));
            log("result", "ok");
        } catch (Throwable throwable) {
            BetterWorldGeneration.LOGGER.error("BWG-SELFTEST result=failed", throwable);
        } finally {
            server.halt(false);
        }
    }

    private static void log(String key, String value) {
        BetterWorldGeneration.LOGGER.info("BWG-SELFTEST {}={}", key, value);
    }
}
