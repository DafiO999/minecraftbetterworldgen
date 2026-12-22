//#if MC >= 26.3
//$$ package com.dafifi.betterworldgen.worldgen;

//$$ import com.dafifi.betterworldgen.GenerationConfig;
//$$ import com.dafifi.betterworldgen.WorldgenRuntime;
//$$ import com.dafifi.betterworldgen.WorldgenSetting;
//$$ import com.mojang.serialization.MapCodec;
//$$ import net.minecraft.util.Interval;
//$$ import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
//$$ import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
//$$ import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
//$$ import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
//$$ import net.minecraft.world.level.levelgen.densityfunction.DfRewriteRule;
//$$ import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

//$$ /**
 //$$ * Minecraft 26.3+ version: wraps one of vanilla's named Overworld noise functions (continents, erosion, ridges, offset,
 //$$ * jaggedness, 3D noise) while the density function compiler inlines it, and transforms its value. Algorithm 1 worlds
 //$$ * generate with algorithm 2 here, because 26.3 rewrote the noise system that algorithm depended on.
 //$$ */
//$$ public final class NoiseAxisFunction implements DensityFunction {
    //$$ public enum Axis {
        //$$ CONTINENTS, EROSION, RIDGES, BASE_3D, OFFSET, JAGGEDNESS,
        //$$ /** Tectonic's own continentalness, erosion and ridges, used when Tectonic follows the layout. */
        //$$ TECTONIC_CONTINENTS, TECTONIC_EROSION, TECTONIC_RIDGES;

        //$$ boolean usesPlan() {
            //$$ return this == CONTINENTS || this == EROSION || this == TECTONIC_CONTINENTS || this == TECTONIC_EROSION;
        //$$ }
    //$$ }

    //$$ private final Axis axis;
    //$$ private final DensityFunction delegate;
    //$$ private final GenerationConfig config;
    //$$ private final double coordinateScale;
    //$$ /** The world designer's layout, which drives continentalness and erosion when a design is used. */
    //$$ private final WorldPlan plan;

    //$$ private NoiseAxisFunction(Axis axis, DensityFunction delegate, GenerationConfig config, WorldPlan plan) {
        //$$ this.axis = axis;
        //$$ this.delegate = delegate;
        //$$ this.config = config;
        //$$ this.plan = plan;
        //$$ this.coordinateScale = switch (axis) {
            //$$ case CONTINENTS, TECTONIC_CONTINENTS -> config.continentSize();
            //$$ case EROSION, TECTONIC_EROSION -> config.mountainSize();
            //$$ case RIDGES, TECTONIC_RIDGES -> 1.0 / config.riverFrequency();
            //$$ default -> 1.0;
        //$$ };
    //$$ }

    //$$ /** Returns a wrapper for the function, or {@code null} when the active settings leave this axis unchanged. */
    //$$ public static DensityFunction create(Axis axis, DensityFunction function) {
        //$$ WorldgenRuntime.State state = WorldgenRuntime.active();
        //$$ // Always the algorithm these worlds got on 26.3 so far, not the newest one, so their terrain keeps matching.
        //$$ GenerationConfig config = state.config().isLegacy() ? state.config().withAlgorithm(GenerationConfig.ALGORITHM_WIRED)
            //$$ : state.config();
        //$$ WorldPlan plan = axis.usesPlan() ? WorldPlan.of(config, state.seed()) : null;
        //$$ boolean changed = switch (axis) {
            //$$ case CONTINENTS -> !config.isLandShapeVanilla();
            //$$ case EROSION -> !config.isVanilla(WorldgenSetting.EROSION) || !config.isVanilla(WorldgenSetting.MOUNTAIN_AMOUNT)
                //$$ || !config.isVanilla(WorldgenSetting.MOUNTAIN_SIZE);
            //$$ case RIDGES -> !config.isWeirdnessVanilla();
            //$$ case BASE_3D -> !config.isVanilla(WorldgenSetting.TERRAIN_ROUGHNESS);
            //$$ case OFFSET -> !config.isVanilla(WorldgenSetting.MOUNTAIN_HEIGHT) || !config.isVanilla(WorldgenSetting.OCEAN_DEPTH);
            //$$ case JAGGEDNESS -> !config.isVanilla(WorldgenSetting.MOUNTAIN_HEIGHT);
            //$$ case TECTONIC_CONTINENTS -> !config.isLandShapeVanilla();
            //$$ case TECTONIC_EROSION -> !config.isVanilla(WorldgenSetting.EROSION) || !config.isVanilla(WorldgenSetting.MOUNTAIN_AMOUNT)
                //$$ || !config.isVanilla(WorldgenSetting.MOUNTAIN_SIZE);
            //$$ case TECTONIC_RIDGES -> !config.isVanilla(WorldgenSetting.RIVER_FREQUENCY) || !config.isVanilla(WorldgenSetting.RIVER_WIDTH);
        //$$ };
        //$$ return changed || plan != null ? new NoiseAxisFunction(axis, function, config, plan) : null;
    //$$ }

    //$$ /** The value at a block column; the plan needs the position, the other transforms only the input value. */
    //$$ float transform(float value, int blockX, int blockZ) {
        //$$ if (this.plan != null && !this.config.isDesigned()) {
            //$$ // Planned mountains on a Natural world: Minecraft's own shape first, the planned ranges on top.
            //$$ return (float) switch (this.axis) {
                //$$ case CONTINENTS -> this.plan.continentalness(blockX, blockZ, NoiseTransforms.continentalness(value, this.config));
                //$$ case EROSION -> NoiseTransforms.erosion(this.plan.erosion(blockX, blockZ, value), this.config);
                //$$ case TECTONIC_CONTINENTS -> this.plan.tectonicContinentalness(blockX, blockZ,
                    //$$ NoiseTransforms.tectonicContinentalness(value, this.config));
                //$$ case TECTONIC_EROSION -> NoiseTransforms.tectonicErosion(this.plan.tectonicErosion(blockX, blockZ, value), this.config);
                //$$ default -> this.transform(value);
            //$$ };
        //$$ }
        //$$ if (this.plan != null) {
            //$$ return (float) switch (this.axis) {
                //$$ case CONTINENTS -> this.plan.continentalness(blockX, blockZ, value);
                //$$ case EROSION -> NoiseTransforms.erosion(this.plan.erosion(blockX, blockZ, value), this.config);
                //$$ case TECTONIC_CONTINENTS -> this.plan.tectonicContinentalness(blockX, blockZ, value);
                //$$ case TECTONIC_EROSION -> NoiseTransforms.tectonicErosion(this.plan.tectonicErosion(blockX, blockZ, value), this.config);
                //$$ default -> this.transform(value);
            //$$ };
        //$$ }
        //$$ return this.transform(value);
    //$$ }

    //$$ float transform(float value) {
        //$$ return (float) switch (this.axis) {
            //$$ case CONTINENTS -> NoiseTransforms.continentalness(value, this.config);
            //$$ case EROSION -> NoiseTransforms.erosion(value, this.config);
            //$$ case RIDGES -> NoiseTransforms.weirdness(value, this.config);
            //$$ case BASE_3D -> value * this.config.terrainRoughness();
            //$$ case OFFSET -> NoiseTransforms.offset(value, this.config);
            //$$ case JAGGEDNESS -> value * this.config.mountainHeight();
            //$$ case TECTONIC_CONTINENTS -> NoiseTransforms.tectonicContinentalness(value, this.config);
            //$$ case TECTONIC_EROSION -> NoiseTransforms.tectonicErosion(value, this.config);
            //$$ case TECTONIC_RIDGES -> NoiseTransforms.tectonicRidges(value, this.config);
        //$$ };
    //$$ }

    //$$ @Override
    //$$ public DensitySampler compileSampler(CompileContext context) {
        //$$ return new Sampler(this, this.delegate.compileSampler(context));
    //$$ }

    //$$ @Override
    //$$ public DensityFunction rewriteChildren(DfRewriteRule rule) {
        //$$ DensityFunction rewritten = rule.rewrite(this.delegate);
        //$$ return rewritten == this.delegate ? this : new NoiseAxisFunction(this.axis, rewritten, this.config, this.plan);
    //$$ }

    //$$ @Override
    //$$ public Interval range() {
        //$$ if (this.plan != null && !this.config.isDesigned()) {
            //$$ // Natural world with planned mountains: the classic transform, widened by what the ranges can add.
            //$$ Interval input = this.delegate.range();
            //$$ float bias = (float) NoiseTransforms.OCEAN_BIAS_SCALE;
            //$$ float shift = (float) (NoiseTransforms.EROSION_BIAS_SCALE + NoiseTransforms.MOUNTAIN_EROSION_SCALE);
            //$$ return switch (this.axis) {
                //$$ case CONTINENTS -> Interval.of(Math.min(input.min(), -1.3F) - bias, Math.max(input.max(), 1.3F) + bias + 0.3F);
                //$$ case EROSION -> Interval.of(Math.min(input.min(), -0.9F) - shift, input.max() + shift);
                //$$ case TECTONIC_CONTINENTS -> Interval.of(-1.0F, 2.3F);
                //$$ default -> this.axis == Axis.TECTONIC_EROSION
                    //$$ ? Interval.of(Math.min(input.min(), -1.0F) - 0.5F, Math.max(input.max(), 1.0F) + 0.5F)
                    //$$ : Interval.mapMonotonic(input, this::transform);
            //$$ };
        //$$ }
        //$$ if (this.axis == Axis.TECTONIC_CONTINENTS) return Interval.of(-1.0F, 2.0F);
        //$$ if (this.axis == Axis.TECTONIC_EROSION) {
            //$$ Interval input = this.delegate.range();
            //$$ return Interval.of(Math.min(input.min(), -1.0F) - 0.5F, Math.max(input.max(), 1.0F) + 0.5F);
        //$$ }
        //$$ if (this.axis == Axis.TECTONIC_RIDGES) return this.delegate.range();
        //$$ if (this.plan != null) {
            //$$ Interval input = this.delegate.range();
            //$$ return this.axis == Axis.CONTINENTS
                //$$ ? Interval.of(Math.min(input.min(), -1.3F), Math.max(input.max(), 1.3F))
                //$$ : Interval.of(Math.min(input.min(), -0.9F) - 0.4F, input.max() + 0.4F);
        //$$ }
        //$$ return Interval.mapMonotonic(this.delegate.range(), this::transform);
    //$$ }

    //$$ @Override
    //$$ public @Axes int domainAxes() {
        //$$ return this.delegate.domainAxes();
    //$$ }

    //$$ @Override
    //$$ public MapCodec<? extends DensityFunction> codec() {
        //$$ // This wrapper only exists in a world's compiled noise graph and is never serialized.
        //$$ return this.delegate.codec();
    //$$ }

    //$$ private record Sampler(NoiseAxisFunction function, DensitySampler input) implements DensitySampler {
        //$$ @Override
        //$$ public float sampleValue(SamplerContext context, int blockX, int blockY, int blockZ) {
            //$$ double scale = this.function.coordinateScale;
            //$$ float value = scale == 1.0 ? this.input.sampleValue(context, blockX, blockY, blockZ)
                //$$ : this.input.sampleValue(context, NoiseTransforms.scaledCoordinate(blockX, scale), blockY,
                    //$$ NoiseTransforms.scaledCoordinate(blockZ, scale));
            //$$ return this.function.transform(value, blockX, blockZ);
        //$$ }

        //$$ @Override
        //$$ public void sampleVolume(SamplerContext context, DensityBuffer outputBuffer, DensityVolume volume) {
            //$$ if (this.function.coordinateScale != 1.0 || this.function.plan != null) {
                //$$ DensitySampler.sampleVolumeNaive(context, outputBuffer, volume, this);
                //$$ return;
            //$$ }
            //$$ this.input.sampleVolume(context, outputBuffer, volume);
            //$$ for (int i = 0; i < outputBuffer.size(); i++) outputBuffer.set(i, this.function.transform(outputBuffer.get(i)));
        //$$ }
    //$$ }
//$$ }
//#else
package com.dafifi.betterworldgen.worldgen;

import com.dafifi.betterworldgen.GenerationConfig;
import com.dafifi.betterworldgen.WorldgenRuntime;
import com.dafifi.betterworldgen.WorldgenSetting;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Wraps one of vanilla's named Overworld noise functions (continents, erosion, ridges, offset, jaggedness, 3D noise) and
 * transforms its
 * value. The settings are captured when the wrapper is created, i.e. when a noise router is built for a world.
 */
public final class NoiseAxisFunction implements DensityFunction {
    public enum Axis {
        CONTINENTS, EROSION, RIDGES, BASE_3D, OFFSET, JAGGEDNESS,
        /** Tectonic's own continentalness, erosion and ridges, used when Tectonic follows the layout. */
        TECTONIC_CONTINENTS, TECTONIC_EROSION, TECTONIC_RIDGES;

        boolean usesPlan() {
            return this == CONTINENTS || this == EROSION || this == TECTONIC_CONTINENTS || this == TECTONIC_EROSION;
        }
    }

    private final Axis axis;
    private final DensityFunction delegate;
    /** The function before any visitor ran. Only legacy (1.0.x) continentalness sampled it; see {@link #compute}. */
    private final DensityFunction unwired;
    private final GenerationConfig config;
    private final double coordinateScale;
    /** The world designer's layout, which drives continentalness and erosion when a design is used. */
    private final WorldPlan plan;
    /** A designed layout replaces Minecraft's shape; otherwise the plan only adds mountain ranges on top of it. */
    private final boolean designed;

    private NoiseAxisFunction(Axis axis, DensityFunction delegate, DensityFunction unwired, GenerationConfig config, WorldPlan plan) {
        this.axis = axis;
        this.delegate = delegate;
        this.unwired = unwired;
        this.config = config;
        this.plan = plan;
        this.designed = plan != null && config.isDesigned();
        this.coordinateScale = switch (axis) {
            case CONTINENTS, TECTONIC_CONTINENTS -> config.continentSize();
            case EROSION -> config.isLegacy() ? 1.0 : config.mountainSize();
            case TECTONIC_EROSION -> config.mountainSize();
            case RIDGES, TECTONIC_RIDGES -> 1.0 / config.riverFrequency();
            default -> 1.0;
        };
    }

    /** Returns a wrapper for the function, or {@code null} when the active settings leave this axis unchanged. */
    public static DensityFunction create(Axis axis, DensityFunction function) {
        WorldgenRuntime.State state = WorldgenRuntime.active();
        GenerationConfig config = state.config();
        WorldPlan plan = axis.usesPlan() ? WorldPlan.of(config, state.seed()) : null;
        boolean current = !config.isLegacy();
        boolean changed = switch (axis) {
            case CONTINENTS -> !config.isLandShapeVanilla();
            case EROSION -> !config.isVanilla(WorldgenSetting.EROSION) || current
                && (!config.isVanilla(WorldgenSetting.MOUNTAIN_AMOUNT) || !config.isVanilla(WorldgenSetting.MOUNTAIN_SIZE));
            case RIDGES -> !config.isWeirdnessVanilla();
            case BASE_3D -> current && !config.isVanilla(WorldgenSetting.TERRAIN_ROUGHNESS);
            case OFFSET -> current && (!config.isVanilla(WorldgenSetting.MOUNTAIN_HEIGHT) || !config.isVanilla(WorldgenSetting.OCEAN_DEPTH));
            case JAGGEDNESS -> current && !config.isVanilla(WorldgenSetting.MOUNTAIN_HEIGHT);
            case TECTONIC_CONTINENTS -> !config.isLandShapeVanilla();
            case TECTONIC_EROSION -> !config.isVanilla(WorldgenSetting.EROSION) || !config.isVanilla(WorldgenSetting.MOUNTAIN_AMOUNT)
                || !config.isVanilla(WorldgenSetting.MOUNTAIN_SIZE);
            case TECTONIC_RIDGES -> !config.isVanilla(WorldgenSetting.RIVER_FREQUENCY) || !config.isVanilla(WorldgenSetting.RIVER_WIDTH);
        };
        return changed || plan != null ? new NoiseAxisFunction(axis, function, function, config, plan) : null;
    }

    @Override
    public double compute(FunctionContext context) {
        return switch (this.axis) {
            case CONTINENTS -> {
                if (this.designed) {
                    yield this.plan.continentalness(context.blockX(), context.blockZ(), this.delegate.compute(context));
                }
                // 1.0.x sampled the scaled position with the unwired function, whose noises were never seeded.
                // Worlds created then keep that behaviour so newly generated chunks still match the old ones.
                DensityFunction sampler = this.config.isLegacy() ? this.unwired : this.delegate;
                double value = NoiseTransforms.continentalness(this.sampleScaled(sampler, context), this.config);
                // Planned mountains on a Natural world come on top of Minecraft's own shape.
                yield this.plan != null ? this.plan.continentalness(context.blockX(), context.blockZ(), value) : value;
            }
            case EROSION -> {
                if (this.designed) {
                    yield NoiseTransforms.erosion(this.plan.erosion(context.blockX(), context.blockZ(), this.delegate.compute(context)), this.config);
                }
                double value = this.sampleScaled(this.delegate, context);
                if (this.plan != null) value = this.plan.erosion(context.blockX(), context.blockZ(), value);
                yield NoiseTransforms.erosion(value, this.config);
            }
            case RIDGES -> NoiseTransforms.weirdness(this.sampleScaled(this.delegate, context), this.config);
            case BASE_3D -> this.delegate.compute(context) * this.config.terrainRoughness();
            case OFFSET -> NoiseTransforms.offset(this.delegate.compute(context), this.config);
            case JAGGEDNESS -> this.delegate.compute(context) * this.config.mountainHeight();
            case TECTONIC_CONTINENTS -> {
                if (this.designed) {
                    yield this.plan.tectonicContinentalness(context.blockX(), context.blockZ(), this.delegate.compute(context));
                }
                double value = NoiseTransforms.tectonicContinentalness(this.sampleScaled(this.delegate, context), this.config);
                yield this.plan != null ? this.plan.tectonicContinentalness(context.blockX(), context.blockZ(), value) : value;
            }
            case TECTONIC_EROSION -> {
                if (this.designed) {
                    yield NoiseTransforms.tectonicErosion(
                        this.plan.tectonicErosion(context.blockX(), context.blockZ(), this.delegate.compute(context)), this.config);
                }
                double value = this.sampleScaled(this.delegate, context);
                if (this.plan != null) value = this.plan.tectonicErosion(context.blockX(), context.blockZ(), value);
                yield NoiseTransforms.tectonicErosion(value, this.config);
            }
            case TECTONIC_RIDGES -> NoiseTransforms.tectonicRidges(this.sampleScaled(this.delegate, context), this.config);
        };
    }

    private double sampleScaled(DensityFunction sampler, FunctionContext context) {
        if (this.coordinateScale == 1.0 && sampler == this.delegate) return sampler.compute(context);
        // Noise-chunk caches are keyed by position, so sampling another position through them stays correct.
        return sampler.compute(new SinglePointContext(
            NoiseTransforms.scaledCoordinate(context.blockX(), this.coordinateScale),
            context.blockY(),
            NoiseTransforms.scaledCoordinate(context.blockZ(), this.coordinateScale)));
    }

    @Override
    public void fillArray(double[] array, ContextProvider contextProvider) {
        if (this.coordinateScale != 1.0 || this.axis == Axis.CONTINENTS || this.axis == Axis.TECTONIC_CONTINENTS || this.plan != null) {
            contextProvider.fillAllDirectly(array, this);
            return;
        }
        this.delegate.fillArray(array, contextProvider);
        for (int i = 0; i < array.length; i++) {
            array[i] = switch (this.axis) {
                case EROSION -> NoiseTransforms.erosion(array[i], this.config);
                case RIDGES -> NoiseTransforms.weirdness(array[i], this.config);
                case BASE_3D -> array[i] * this.config.terrainRoughness();
                case OFFSET -> NoiseTransforms.offset(array[i], this.config);
                case JAGGEDNESS -> array[i] * this.config.mountainHeight();
                case TECTONIC_EROSION -> NoiseTransforms.tectonicErosion(array[i], this.config);
                case TECTONIC_RIDGES -> NoiseTransforms.tectonicRidges(array[i], this.config);
                case CONTINENTS, TECTONIC_CONTINENTS -> array[i];
            };
        }
    }

    //#if MC >= 26.2
    //$$ @Override
    //$$ public DensityFunction mapChildren(Visitor visitor) {
    //$$     return new NoiseAxisFunction(this.axis, visitor.apply(this.delegate), this.unwired, this.config, this.plan);
    //$$ }
    //#else
    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new NoiseAxisFunction(this.axis, this.delegate.mapAll(visitor), this.unwired, this.config, this.plan));
    }
    //#endif

    @Override
    public double minValue() {
        return switch (this.axis) {
            case CONTINENTS -> Math.min(this.delegate.minValue(), -1.3) - NoiseTransforms.OCEAN_BIAS_SCALE;
            case EROSION -> Math.min(this.delegate.minValue(), -0.9) - NoiseTransforms.EROSION_BIAS_SCALE - NoiseTransforms.MOUNTAIN_EROSION_SCALE;
            case RIDGES -> this.delegate.minValue();
            case BASE_3D -> this.delegate.minValue() * this.config.terrainRoughness();
            case OFFSET -> Math.min(this.delegate.minValue(), NoiseTransforms.offset(this.delegate.minValue(), this.config));
            case JAGGEDNESS -> this.delegate.minValue() * this.config.mountainHeight();
            case TECTONIC_CONTINENTS -> -1.0;
            case TECTONIC_EROSION -> Math.min(this.delegate.minValue(), -1.0) - 0.5;
            case TECTONIC_RIDGES -> this.delegate.minValue();
        };
    }

    @Override
    public double maxValue() {
        return switch (this.axis) {
            case CONTINENTS -> Math.max(this.delegate.maxValue(), 1.3) + NoiseTransforms.OCEAN_BIAS_SCALE + (this.plan != null ? 0.3 : 0.0);
            case EROSION -> this.delegate.maxValue() + NoiseTransforms.EROSION_BIAS_SCALE + NoiseTransforms.MOUNTAIN_EROSION_SCALE;
            case RIDGES -> this.delegate.maxValue();
            case BASE_3D -> this.delegate.maxValue() * this.config.terrainRoughness();
            case OFFSET -> Math.max(this.delegate.maxValue(), NoiseTransforms.offset(this.delegate.maxValue(), this.config));
            case JAGGEDNESS -> this.delegate.maxValue() * this.config.mountainHeight();
            case TECTONIC_CONTINENTS -> this.plan != null ? 2.3 : 2.0;
            case TECTONIC_EROSION -> Math.max(this.delegate.maxValue(), 1.0) + 0.5;
            case TECTONIC_RIDGES -> this.delegate.maxValue();
        };
    }

    /**
     * Tectonic's inputs sit inside its flat caches, which are shared between all functions that are equal. Equal
     * wrappers keep that sharing; without it every reference would fill its own copy of Tectonic's caches.
     */
    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!this.isTectonic() || !(other instanceof NoiseAxisFunction function)) return false;
        return function.axis == this.axis && function.plan == this.plan && function.config.equals(this.config)
            && function.delegate.equals(this.delegate) && function.unwired.equals(this.unwired);
    }

    @Override
    public int hashCode() {
        return this.isTectonic() ? 31 * this.axis.hashCode() + this.delegate.hashCode() : System.identityHashCode(this);
    }

    private boolean isTectonic() {
        return this.axis == Axis.TECTONIC_CONTINENTS || this.axis == Axis.TECTONIC_EROSION || this.axis == Axis.TECTONIC_RIDGES;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        // This wrapper only exists in a world's runtime noise graph and is never serialized.
        return this.delegate.codec();
    }
}
//#endif
