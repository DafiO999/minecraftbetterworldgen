package com.dafifi.betterworldgen.worldgen;

import com.dafifi.betterworldgen.GenerationConfig;
import com.dafifi.betterworldgen.WorldgenRuntime;
import com.dafifi.betterworldgen.compat.Compat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;

/**
 * Samples the world a seed and settings would generate, without a running world: the same noise router, terrain and
 * biome source the server builds, created in memory for one config. Used by the Create World preview and by the
 * self-test that checks the preview against a real generated world.
 *
 * <p>Everything that reads the mod's settings runs with them installed on the calling thread: creating the noise
 * router, creating the climate sampler, and every column lookup (on 26.3 density functions are compiled lazily during
 * lookups). So any thread can call {@link #column}.
 *
 * <p>Create samplers one at a time, and never while a world with another seed starts or runs: see {@link LateBiomes}.
 */
public final class PreviewSampler {
    private final NoiseBasedChunkGenerator generator;
    private final BiomeSource biomeSource;
    private final LevelHeightAccessor heightAccessor;
    private final WorldgenRuntime.State state;
    private final RandomState randomState;
    private final Climate.Sampler climate;

    /** {@code temperature} is the biome's own, for map colours of biomes with unfamiliar names. */
    public record Column(int height, String biome, float temperature) {}

    private PreviewSampler(NoiseBasedChunkGenerator generator, RegistryAccess registries, GenerationConfig config, long seed) {
        this.generator = generator;
        NoiseGeneratorSettings settings = generator.generatorSettings().value();
        this.heightAccessor = LevelHeightAccessor.create(settings.noiseSettings().minY(), settings.noiseSettings().height());
        this.state = new WorldgenRuntime.State(config, seed);
        WorldgenRuntime.State previous = WorldgenRuntime.threadOverride();
        WorldgenRuntime.setThreadOverride(this.state);
        try {
            this.randomState = Compat.createRandomState(settings, registries, seed);
            this.climate = Compat.climateSampler(this.randomState);
            this.biomeSource = LateBiomes.withLateBiomes(generator, registries, seed);
        } finally {
            WorldgenRuntime.setThreadOverride(previous);
        }
    }

    /** A sampler for the Overworld generator, or {@code null} when it is not noise based (superflat, debug, modded). */
    public static PreviewSampler create(ChunkGenerator generator, RegistryAccess registries, GenerationConfig config, long seed) {
        return generator instanceof NoiseBasedChunkGenerator noise ? new PreviewSampler(noise, registries, config, seed) : null;
    }

    public int seaLevel() {
        return this.generator.getSeaLevel();
    }

    /** Terrain height (ocean floor, before carvers) and surface biome of one column. */
    public Column column(int x, int z) {
        WorldgenRuntime.State previous = WorldgenRuntime.threadOverride();
        WorldgenRuntime.setThreadOverride(this.state);
        try {
            int height = this.generator.getFirstFreeHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, this.heightAccessor, this.randomState);
            int surface = Math.max(height, this.generator.getSeaLevel());
            Holder<Biome> biome = Compat.biomeAt(this.biomeSource, QuartPos.fromBlock(x), QuartPos.fromBlock(surface),
                QuartPos.fromBlock(z), this.climate);
            return new Column(height, Compat.biomeName(biome), biome.value().getBaseTemperature());
        } finally {
            WorldgenRuntime.setThreadOverride(previous);
        }
    }

    /** Where Minecraft's own search would put the world spawn, before it looks for safe ground nearby. Self-test only. */
    public BlockPos spawn() {
        WorldgenRuntime.State previous = WorldgenRuntime.threadOverride();
        WorldgenRuntime.setThreadOverride(this.state);
        try {
            //#if MC >= 26.3
            //$$ return this.generator.getOrigin(this.randomState).getWorldPosition();
            //#else
            return this.climate.findSpawnPosition();
            //#endif
        } finally {
            WorldgenRuntime.setThreadOverride(previous);
        }
    }
}
