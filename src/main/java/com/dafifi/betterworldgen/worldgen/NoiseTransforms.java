package com.dafifi.betterworldgen.worldgen;

import com.dafifi.betterworldgen.GenerationConfig;

/**
 * Pure math applied to vanilla's own Overworld noise axes. Every transform is the identity at the Vanilla value,
 * continuous, and monotonic, so vanilla's terrain splines and biome tables keep working on the result.
 */
public final class NoiseTransforms {
    /** Continentalness shift per unit of ocean amount away from Vanilla. */
    public static final double OCEAN_BIAS_SCALE = 0.32;
    /** Lowest continentalness that is still ordinary deep ocean, a little above vanilla's mushroom islands. */
    static final double DEEPEST_OCEAN = -1.0;
    /** Erosion shift at the extremes of the Erosion setting. */
    public static final double EROSION_BIAS_SCALE = 0.4;
    /** Erosion shift per unit of mountain amount away from Vanilla (lower erosion is where vanilla builds mountains). */
    public static final double MOUNTAIN_EROSION_SCALE = 0.35;
    /** Terrain offset of roughly Y=100: mountain height scales the offset above this level. */
    static final double MOUNTAIN_BASE_OFFSET = -0.22;
    /** Terrain offset of a surface at sea level (Y=63): ocean depth scales the offset below this level. */
    static final double SEA_LEVEL_OFFSET = -0.508;
    /** Offset of roughly Y=270, above which scaled mountains are compressed so peaks stay below the build limit. */
    static final double OFFSET_SOFT_CAP = 1.1;
    /** Most terrain offset added above the soft cap (about 30 blocks). */
    static final double OFFSET_HEADROOM = 0.25;

    /** Half-width, in |weirdness|, of the valley band where vanilla carves rivers (peaks-and-valleys below -0.85). */
    static final double RIVER_BAND = 0.05;
    /** Weirdness magnitude where peaks-and-valleys reaches its maximum (the ridge tops). */
    static final double PEAK_CENTER = 2.0 / 3.0;
    static final double PEAK_BAND = 0.1;
    static final double PEAK_REACH = 1.0 / 3.0;

    /** Centre and half-width of vanilla's coast continentalness band, where beaches are placed. */
    static final double COAST_CENTER = -0.15;
    static final double COAST_BAND = 0.04;
    static final double COAST_REACH = 0.12;

    private NoiseTransforms() {}

    public static double oceanBias(GenerationConfig config) {
        return (1.0 - config.oceanAmount()) * OCEAN_BIAS_SCALE;
    }

    /** Continentalness with Ocean Amount applied. */
    public static double continentalness(double continentalness, GenerationConfig config) {
        double shifted = continentalness + oceanBias(config);
        // Below about -1.05 vanilla raises mushroom islands. More ocean must not turn deep ocean into them, so only
        // Minecraft's own reach that far. Until mod 1.5.2 they covered up to a tenth of ocean-heavy worlds.
        if (config.algorithm() < GenerationConfig.ALGORITHM_SEAMLESS || shifted >= DEEPEST_OCEAN) return shifted;
        return Math.max(shifted, Math.min(continentalness, DEEPEST_OCEAN));
    }

    public static double erosion(double erosion, GenerationConfig config) {
        double result = erosion + config.erosion() * EROSION_BIAS_SCALE;
        if (!config.isLegacy()) result -= (config.mountainAmount() - 1.0) * MOUNTAIN_EROSION_SCALE;
        return result;
    }

    /**
     * {@link #erosion} for Tectonic's folded erosion noise, where mountains rise close to zero: more erosion or fewer
     * mountains move the value away from zero, keeping its sign.
     */
    public static double tectonicErosion(double erosion, GenerationConfig config) {
        double shift = 0.5 * (config.erosion() * EROSION_BIAS_SCALE - (config.mountainAmount() - 1.0) * MOUNTAIN_EROSION_SCALE);
        if (shift == 0.0) return erosion;
        return Math.copySign(Math.max(0.0, Math.abs(erosion) + shift), erosion);
    }

    /** Tectonic's continentalness with Ocean Amount applied, inside the range Tectonic clamps it to. */
    public static double tectonicContinentalness(double continentalness, GenerationConfig config) {
        return Math.max(-1.0, Math.min(2.0, continentalness + oceanBias(config)));
    }

    /** {@link #weirdness} for Tectonic's ridge noise: river width only, since Tectonic shapes its own peaks. */
    public static double tectonicRidges(double ridges, GenerationConfig config) {
        double magnitude = Math.abs(ridges);
        if (magnitude >= 1.0) return ridges;
        return Math.copySign(stretch(magnitude, 0.0, RIVER_BAND, 1.0, config.riverWidth()), ridges);
    }

    /**
     * Transforms the terrain offset (vanilla's base surface height): below sea level it scales the depth of the seabed,
     * above about Y=100 it scales the height of hills and mountains.
     */
    public static double offset(double offset, GenerationConfig config) {
        if (offset < SEA_LEVEL_OFFSET) return SEA_LEVEL_OFFSET + (offset - SEA_LEVEL_OFFSET) * config.oceanDepth();
        if (offset <= MOUNTAIN_BASE_OFFSET || config.mountainHeight() == 1.0) return offset;
        double scaled = MOUNTAIN_BASE_OFFSET + (offset - MOUNTAIN_BASE_OFFSET) * config.mountainHeight();
        // Taller mountains are compressed above the cap (or above the original height, if that is higher): the extra
        // height approaches OFFSET_HEADROOM asymptotically, so even 300 % peaks stay below the build limit.
        double cap = Math.max(OFFSET_SOFT_CAP, offset);
        return scaled <= cap ? scaled : cap + OFFSET_HEADROOM * (1.0 - Math.exp(-(scaled - cap) / OFFSET_HEADROOM));
    }

    /**
     * Widens or narrows the river valleys (weirdness near 0) and the high ridges (|weirdness| near 2/3) while keeping
     * the sign of weirdness, which vanilla uses to choose biome variants.
     */
    public static double weirdness(double weirdness, GenerationConfig config) {
        double magnitude = Math.abs(weirdness);
        if (magnitude >= 1.0) return weirdness;
        magnitude = stretch(magnitude, 0.0, RIVER_BAND, 1.0, config.riverWidth());
        magnitude = stretchAround(magnitude, PEAK_CENTER, PEAK_BAND, PEAK_REACH, config.peaks());
        return Math.copySign(magnitude, weirdness);
    }

    /** Widens or narrows the band of continentalness that vanilla turns into beaches. Used for biome lookups only. */
    public static double beachContinentalness(double continentalness, GenerationConfig config) {
        return stretchAround(continentalness, COAST_CENTER, COAST_BAND, COAST_REACH, config.beachWidth());
    }

    /**
     * Maps [origin, origin + band * factor] onto [origin, origin + band] and [origin + band * factor, end] onto
     * [origin + band, end], so the band covers {@code factor} times more of the input range.
     */
    static double stretch(double value, double origin, double band, double end, double factor) {
        if (factor == 1.0) return value;
        double scaledBand = Math.min(band * factor, (end - origin) * 0.95);
        double offset = value - origin;
        if (offset <= scaledBand) return origin + offset * band / scaledBand;
        if (value >= end) return value;
        return origin + band + (offset - scaledBand) * (end - origin - band) / (end - origin - scaledBand);
    }

    /** {@link #stretch} applied symmetrically on both sides of {@code center}, reaching identity at {@code reach}. */
    static double stretchAround(double value, double center, double band, double reach, double factor) {
        if (factor == 1.0) return value;
        double offset = value - center;
        double distance = Math.abs(offset);
        if (distance >= reach) return value;
        return center + Math.copySign(stretch(distance, 0.0, band, reach, factor), offset);
    }

    public static int scaledCoordinate(int coordinate, double scale) {
        return scale == 1.0 ? coordinate : (int) Math.round(coordinate / scale);
    }
}
