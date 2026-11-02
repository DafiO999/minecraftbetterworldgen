package com.dafifi.betterworldgen;

import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Climate;

/** Deterministic, allocation-free noise used to statistically steer vanilla generation. */
public final class GenerationSampler {
    private static final long CONTINENT_SALT = 0x4D595DF4D0F33173L;
    private static final long MOUNTAIN_SALT = 0x2D358DCCAA6C78A5L;
    private static final long ROUGHNESS_SALT = 0x8BB84B93962EACC9L;
    private static final long TEMPERATURE_SALT = 0x632BE59BD9B4E019L;
    private static final long HUMIDITY_SALT = 0x9E3779B97F4A7C15L;

    private GenerationSampler() {}

    public static double modifyDensity(double vanillaDensity, int x, int y, int z, double continentalness,
        GenerationConfig config, long seed) {
        if (config.isVanilla()) return vanillaDensity;

        double result = vanillaDensity;

        // Ocean depth is restricted to ocean columns and a safe seabed band. It never reaches the lava layer.
        if (Math.abs(config.oceanDepth() - 1.0) > 0.001 && y > 4 && y < 64) {
            double oceanFactor = Mth.clamp((-0.11 - continentalness) / 0.45, 0.0, 1.0);
            double depthEnvelope = smoothstep(5.0, 24.0, y) * (1.0 - smoothstep(55.0, 64.0, y));
            result += (1.0 - config.oceanDepth()) * 0.12 * oceanFactor * depthEnvelope;
        }

        double vanillaRidge = mountainField(seed, x, z, 1.0, 1.0);
        double requestedRidge = mountainField(seed, x, z, config.mountainSize(), config.mountainAmount()) * config.mountainHeight();
        double mountainDifference = requestedRidge - vanillaRidge;
        if (Math.abs(mountainDifference) > 0.0001 && y > 42) {
            double verticalEnvelope = Mth.clamp((245.0 - y) / 175.0, 0.0, 1.0);
            result += mountainDifference * 0.52 * verticalEnvelope;
        }

        if (config.terrainRoughness() > 1.0 && y > 30 && y < 220) {
            double detail = fbm3(seed ^ ROUGHNESS_SALT, x, y, z, 88.0, 3);
            double terrainBand = smoothstep(30.0, 68.0, y) * (1.0 - smoothstep(180.0, 220.0, y));
            result += detail * 0.13 * (config.terrainRoughness() - 1.0) * terrainBand;
        }

        return result;
    }

    public static Climate.TargetPoint sampleClimate(Climate.Sampler sampler, int x, int y, int z, GenerationConfig config) {
        if (config.isVanilla()) return sampler.sample(x, y, z);

        int climateX = scaledCoordinate(x, config.climateRegionSize());
        int climateZ = scaledCoordinate(z, config.climateRegionSize());
        Climate.TargetPoint climate = sampler.sample(climateX, y, climateZ);

        long continentalness = climate.continentalness();
        if (Math.abs(config.continentSize() - config.climateRegionSize()) > 0.001) {
            Climate.TargetPoint landShape = sampler.sample(scaledCoordinate(x, config.continentSize()), y, scaledCoordinate(z, config.continentSize()));
            continentalness = landShape.continentalness();
        }

        long temperature = climate.temperature() + Climate.quantizeCoord((float)(config.temperature() * 0.65));
        long humidity = climate.humidity() + Climate.quantizeCoord((float)(config.humidity() * 0.65));
        continentalness += Climate.quantizeCoord((float)ContinentalnessDensityFunction.oceanBias(config));
        long erosion = climate.erosion() - Climate.quantizeCoord((float)((config.mountainAmount() - 1.0) * 0.22));

        return new Climate.TargetPoint(temperature, humidity, continentalness, erosion, climate.depth(), climate.weirdness());
    }

    public static PreviewPoint preview(long seed, double mapX, double mapZ, GenerationConfig config) {
        double continent = fbm2(seed ^ CONTINENT_SALT, mapX, mapZ, 22.0 * config.continentSize(), 4)
            + (1.0 - config.oceanAmount()) * 0.58;
        double mountain = mountainField(seed, mapX * 58.0, mapZ * 58.0, config.mountainSize(), config.mountainAmount());
        double roughness = fbm2(seed ^ ROUGHNESS_SALT, mapX, mapZ, 2.8, 3) * config.terrainRoughness();
        double height = 61.0 + continent * 25.0 + mountain * 62.0 * config.mountainHeight() + roughness * 5.0;
        double temperature = fbm2(seed ^ TEMPERATURE_SALT, mapX, mapZ, 9.0 * config.climateRegionSize(), 3) + config.temperature();
        double humidity = fbm2(seed ^ HUMIDITY_SALT, mapX, mapZ, 8.0 * config.climateRegionSize(), 3) + config.humidity();
        return new PreviewPoint(height, temperature, humidity, continent, mountain);
    }

    private static int scaledCoordinate(int coordinate, double scale) {
        return (int)Math.round(coordinate / scale);
    }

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
        long h = seed ^ (long)x * 0x632BE59BD9B4E019L ^ (long)y * 0x9E3779B97F4A7C15L ^ (long)z * 0xC6BC279692B5CC83L;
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

    private static double smoothstep(double edge0, double edge1, double value) {
        if (edge1 <= edge0) return value >= edge1 ? 1.0 : 0.0;
        double t = Mth.clamp((value - edge0) / (edge1 - edge0), 0.0, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }

    public record PreviewPoint(double height, double temperature, double humidity, double continentalness, double mountain) {}
}
