package com.dafifi.betterworldgen.worldgen;

import com.dafifi.betterworldgen.GenerationConfig;
import com.dafifi.betterworldgen.WorldgenRuntime;
import com.dafifi.betterworldgen.WorldgenSetting;
import net.minecraft.util.Mth;
//#if MC < 26.3
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.DensityFunction;
//#endif

/** Deterministic, allocation-free math used to steer vanilla generation. */
public final class GenerationSampler {
    private static final long MOUNTAIN_SALT = 0x2D358DCCAA6C78A5L;
    private static final long ROUGHNESS_SALT = 0x8BB84B93962EACC9L;

    private GenerationSampler() {}

    /** How strongly a column counts as ocean floor, from its (modified) continentalness. */
    static double oceanFactor(double continentalness) {
        return clamp((-0.11 - continentalness) / 0.45, 0.0, 1.0);
    }

    /** Algorithm 1 mountains: relief of the requested field minus the relief of the same field at Vanilla values. */
    static double mountainDifference(long seed, int x, int z, GenerationConfig config) {
        double vanillaRidge = mountainField(seed, x, z, 1.0, 1.0);
        double requestedRidge = mountainField(seed, x, z, config.mountainSize(), config.mountainAmount()) * config.mountainHeight();
        return requestedRidge - vanillaRidge;
    }

    static double modifyDensity(double density, int x, int y, int z, double oceanFactor, double mountainDifference,
        GenerationConfig config, long seed) {
        double result = density;

        // Ocean depth is restricted to ocean columns and a safe seabed band. It never reaches the lava layer.
        if (oceanFactor > 0.0 && y > 4 && y < 64 && !config.isVanilla(WorldgenSetting.OCEAN_DEPTH)) {
            double depthEnvelope = smoothstep(5.0, 24.0, y) * (1.0 - smoothstep(55.0, 64.0, y));
            result += (1.0 - config.oceanDepth()) * 0.12 * oceanFactor * depthEnvelope;
        }

        if (Math.abs(mountainDifference) > 0.0001 && y > 42) {
            double verticalEnvelope = clamp((245.0 - y) / 175.0, 0.0, 1.0);
            result += mountainDifference * 0.52 * verticalEnvelope;
        }

        // Algorithm 1 added value noise for extra roughness; newer worlds scale vanilla's 3D noise instead.
        if (config.isLegacy() && config.terrainRoughness() > 1.0 && y > 30 && y < 220) {
            double detail = fbm3(seed ^ ROUGHNESS_SALT, x, y, z, 88.0, 3);
            double terrainBand = smoothstep(30.0, 68.0, y) * (1.0 - smoothstep(180.0, 220.0, y));
            result += detail * 0.13 * (config.terrainRoughness() - 1.0) * terrainBand;
        }

        return result;
    }

    //#if MC < 26.3
    /** Smoothing used by algorithm 1: blends toward the average density of four neighbours 12 blocks away. */
    static double legacySmooth(DensityFunction sampler, double density, int x, int y, int z, GenerationConfig config) {
        double average = sampler.compute(new DensityFunction.SinglePointContext(x, y, z));
        average += sampler.compute(new DensityFunction.SinglePointContext(x + 12, y, z));
        average += sampler.compute(new DensityFunction.SinglePointContext(x - 12, y, z));
        average += sampler.compute(new DensityFunction.SinglePointContext(x, y, z + 12));
        average += sampler.compute(new DensityFunction.SinglePointContext(x, y, z - 12));
        average /= 5.0;
        return density + (average - density) * (1.0 - config.terrainRoughness());
    }

    /**
     * The climate point used for biome placement (and the world spawn search) at a quart position, from the unadjusted
     * climate sampler of an Overworld-style noise router.
     *
     * <p>Erosion, weirdness and depth come from the same position the terrain uses (already transformed by
     * {@link NoiseAxisFunction}, including the mountain controls), so river, peak and plateau biomes stay on matching
     * terrain. Only temperature and humidity are sampled at the scaled climate-region position.
     *
     * <p>{@code applyLandShape} says whether the sampler reads vanilla's own continentalness noise, which the terrain reads
     * with the land-shape controls applied but the climate sampler reads unchanged, so they are applied here. When a
     * world generation mod routes continentalness through its own files (Terralith), the sampler already reads the
     * transformed value; when a mod replaces it (Tectonic), the terrain ignores the land-shape controls. Either way the
     * sampler's value is the one the terrain was built from and is used as it is.
     *
     * <p>{@code distant} samples the scaled positions. It is {@code sampler} itself, except for a sampler that caches one
     * chunk: inside that chunk the cache rounds positions to 4 blocks.
     */
    public static Climate.TargetPoint sampleClimate(Climate.Sampler sampler, Climate.Sampler distant, int x, int y, int z,
        WorldgenRuntime.State state, boolean applyLandShape) {
        GenerationConfig config = state.config();
        if (config.isVanilla()) return sampler.sample(x, y, z);
        if (config.isLegacy() && applyLandShape) return sampleClimateLegacy(sampler, x, y, z, config);

        Climate.TargetPoint terrain = sampler.sample(x, y, z);
        // Stretched regions are sampled at block precision, like the terrain. Until mod 1.5.2 they were sampled in steps
        // of 4 blocks, which stretched into square biome borders up to 24 blocks wide; those worlds keep them.
        boolean precise = config.algorithm() >= GenerationConfig.ALGORITHM_SEAMLESS;
        Climate.TargetPoint climate = precise ? preciseClimate(distant, terrain, x, y, z, config.climateRegionSize())
            : config.isVanilla(WorldgenSetting.CLIMATE_REGION_SIZE) ? terrain
            : sampler.sample(NoiseTransforms.scaledCoordinate(x, config.climateRegionSize()), y,
                NoiseTransforms.scaledCoordinate(z, config.climateRegionSize()));

        double continentalness;
        if (!applyLandShape) {
            continentalness = Climate.unquantizeCoord(terrain.continentalness());
        } else if (config.isDesigned()) {
            // Quart coordinates to blocks: the same plan values the terrain was built from.
            WorldPlan plan = WorldPlan.of(config, state.seed());
            continentalness = plan.continentalness(x << 2, z << 2, Climate.unquantizeCoord(terrain.continentalness()));
        } else if (config.isLandShapeVanilla()) {
            continentalness = Climate.unquantizeCoord(terrain.continentalness());
        } else if (precise && !config.isVanilla(WorldgenSetting.CONTINENT_SIZE)) {
            continentalness = NoiseTransforms.continentalness(
                Climate.unquantizeCoord(sampleScaled(distant.continentalness(), x, y, z, config.continentSize())), config);
        } else {
            Climate.TargetPoint landShape = config.isVanilla(WorldgenSetting.CONTINENT_SIZE) ? terrain
                : sampler.sample(NoiseTransforms.scaledCoordinate(x, config.continentSize()), y,
                    NoiseTransforms.scaledCoordinate(z, config.continentSize()));
            continentalness = NoiseTransforms.continentalness(Climate.unquantizeCoord(landShape.continentalness()), config);
        }
        if (applyLandShape && config.hasPlannedMountains()) {
            // Planned mountains on a Natural world, on top of Minecraft's own shape, as the terrain has them.
            continentalness = WorldPlan.of(config, state.seed()).continentalness(x << 2, z << 2, continentalness);
        }
        continentalness = NoiseTransforms.beachContinentalness(continentalness, config);

        long temperature = climate.temperature() + Climate.quantizeCoord((float) (config.temperature() * 0.65));
        long humidity = climate.humidity() + Climate.quantizeCoord((float) (config.humidity() * 0.65));
        return new Climate.TargetPoint(temperature, humidity, Climate.quantizeCoord((float) continentalness), terrain.erosion(),
            terrain.depth(), terrain.weirdness());
    }

    /** {@code terrain} with the temperature and humidity of climate regions {@code scale} times their size. */
    private static Climate.TargetPoint preciseClimate(Climate.Sampler sampler, Climate.TargetPoint terrain, int x, int y, int z,
        double scale) {
        if (scale == 1.0) return terrain;
        return new Climate.TargetPoint(sampleScaled(sampler.temperature(), x, y, z, scale),
            sampleScaled(sampler.humidity(), x, y, z, scale), terrain.continentalness(), terrain.erosion(), terrain.depth(),
            terrain.weirdness());
    }

    /** One climate input at a quart position, with its scale applied to the block position. */
    private static long sampleScaled(DensityFunction function, int x, int y, int z, double scale) {
        return Climate.quantizeCoord((float) function.compute(new DensityFunction.SinglePointContext(
            NoiseTransforms.scaledCoordinate(QuartPos.toBlock(x), scale), QuartPos.toBlock(y),
            NoiseTransforms.scaledCoordinate(QuartPos.toBlock(z), scale))));
    }

    /** Biome sampling exactly as mod versions 1.0.x did it, for worlds created with them. */
    private static Climate.TargetPoint sampleClimateLegacy(Climate.Sampler sampler, int x, int y, int z, GenerationConfig config) {
        int climateX = NoiseTransforms.scaledCoordinate(x, config.climateRegionSize());
        int climateZ = NoiseTransforms.scaledCoordinate(z, config.climateRegionSize());
        Climate.TargetPoint climate = sampler.sample(climateX, y, climateZ);

        long continentalness = climate.continentalness();
        if (Math.abs(config.continentSize() - config.climateRegionSize()) > 0.001) {
            Climate.TargetPoint landShape = sampler.sample(NoiseTransforms.scaledCoordinate(x, config.continentSize()), y,
                NoiseTransforms.scaledCoordinate(z, config.continentSize()));
            continentalness = landShape.continentalness();
        }

        long temperature = climate.temperature() + Climate.quantizeCoord((float) (config.temperature() * 0.65));
        long humidity = climate.humidity() + Climate.quantizeCoord((float) (config.humidity() * 0.65));
        continentalness += Climate.quantizeCoord((float) NoiseTransforms.oceanBias(config));
        long erosion = climate.erosion() - Climate.quantizeCoord((float) ((config.mountainAmount() - 1.0) * 0.22));
        return new Climate.TargetPoint(temperature, humidity, continentalness, erosion, climate.depth(), climate.weirdness());
    }

    //#endif

    private static double mountainField(long seed, double x, double z, double size, double amount) {
        double ridge = 1.0 - Math.abs(fbm2(seed ^ MOUNTAIN_SALT, x, z, 720.0 * size, 4));
        double threshold = 0.70 - (amount - 1.0) * 0.25;
        return smoothstep(threshold, Math.min(0.99, threshold + 0.25), ridge);
    }

    private static double fbm2(long seed, double x, double z, double scale, int octaves) {
        double sum = 0.0;
        double amplitude = 1.0;
        double normalization = 0.0;
        for (int octave = 0; octave < octaves; octave++) {
            sum += valueNoise2(seed + octave * 0x632BE59BD9B4E019L, x / scale, z / scale) * amplitude;
            normalization += amplitude;
            amplitude *= 0.5;
            scale *= 0.5;
        }
        return sum / normalization;
    }

    private static double fbm3(long seed, double x, double y, double z, double scale, int octaves) {
        double sum = 0.0;
        double amplitude = 1.0;
        double normalization = 0.0;
        for (int octave = 0; octave < octaves; octave++) {
            sum += valueNoise3(seed + octave * 0x9E3779B97F4A7C15L, x / scale, y / scale, z / scale) * amplitude;
            normalization += amplitude;
            amplitude *= 0.5;
            scale *= 0.5;
        }
        return sum / normalization;
    }

    private static double valueNoise2(long seed, double x, double z) {
        int x0 = Mth.floor(x);
        int z0 = Mth.floor(z);
        double tx = fade(x - x0);
        double tz = fade(z - z0);
        double a = Mth.lerp(tx, hash(seed, x0, 0, z0), hash(seed, x0 + 1, 0, z0));
        double b = Mth.lerp(tx, hash(seed, x0, 0, z0 + 1), hash(seed, x0 + 1, 0, z0 + 1));
        return Mth.lerp(tz, a, b);
    }

    private static double valueNoise3(long seed, double x, double y, double z) {
        int x0 = Mth.floor(x);
        int y0 = Mth.floor(y);
        int z0 = Mth.floor(z);
        double tx = fade(x - x0);
        double ty = fade(y - y0);
        double tz = fade(z - z0);
        double z00 = Mth.lerp(tx, hash(seed, x0, y0, z0), hash(seed, x0 + 1, y0, z0));
        double z10 = Mth.lerp(tx, hash(seed, x0, y0 + 1, z0), hash(seed, x0 + 1, y0 + 1, z0));
        double z01 = Mth.lerp(tx, hash(seed, x0, y0, z0 + 1), hash(seed, x0 + 1, y0, z0 + 1));
        double z11 = Mth.lerp(tx, hash(seed, x0, y0 + 1, z0 + 1), hash(seed, x0 + 1, y0 + 1, z0 + 1));
        return Mth.lerp(tz, Mth.lerp(ty, z00, z10), Mth.lerp(ty, z01, z11));
    }

    private static double hash(long seed, int x, int y, int z) {
        long h = seed ^ (long) x * 0x632BE59BD9B4E019L ^ (long) y * 0x9E3779B97F4A7C15L ^ (long) z * 0xC6BC279692B5CC83L;
        h ^= h >>> 27;
        h *= 0x3C79AC492BA7B653L;
        h ^= h >>> 33;
        h *= 0x1C69B3F74AC4AE35L;
        h ^= h >>> 27;
        return ((h >>> 11) * 0x1.0p-53) * 2.0 - 1.0;
    }

    private static double fade(double value) {
        return value * value * value * (value * (value * 6.0 - 15.0) + 10.0);
    }

    /** {@code value} limited to min..max. Minecraft 26.4 removed {@code Mth.clamp}, and 1.20.1's Java 17 has no {@code Math.clamp}. */
    static double clamp(double value, double min, double max) {
        return value < min ? min : Math.min(value, max);
    }

    static double smoothstep(double edge0, double edge1, double value) {
        if (edge1 <= edge0) return value >= edge1 ? 1.0 : 0.0;
        double t = clamp((value - edge0) / (edge1 - edge0), 0.0, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }
}
