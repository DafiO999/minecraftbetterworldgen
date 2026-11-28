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
 //$$ * generate with the current algorithm here, because 26.3 rewrote the noise system that algorithm depended on.
 //$$ */
//$$ public final class NoiseAxisFunction implements DensityFunction {
    //$$ public enum Axis { CONTINENTS, EROSION, RIDGES, BASE_3D, OFFSET, JAGGEDNESS }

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
            //$$ case CONTINENTS -> config.continentSize();
            //$$ case EROSION -> config.mountainSize();
            //$$ case RIDGES -> 1.0 / config.riverFrequency();
            //$$ default -> 1.0;
        //$$ };
    //$$ }

    //$$ /** Returns a wrapper for the function, or {@code null} when the active settings leave this axis unchanged. */
    //$$ public static DensityFunction create(Axis axis, DensityFunction function) {
        //$$ WorldgenRuntime.State state = WorldgenRuntime.active();
        //$$ GenerationConfig config = state.config().withAlgorithm(GenerationConfig.ALGORITHM_CURRENT);
        //$$ WorldPlan plan = axis == Axis.CONTINENTS || axis == Axis.EROSION ? WorldPlan.of(config, state.seed()) : null;
        //$$ boolean changed = switch (axis) {
            //$$ case CONTINENTS -> !config.isLandShapeVanilla();
            //$$ case EROSION -> !config.isVanilla(WorldgenSetting.EROSION) || !config.isVanilla(WorldgenSetting.MOUNTAIN_AMOUNT)
                //$$ || !config.isVanilla(WorldgenSetting.MOUNTAIN_SIZE);
            //$$ case RIDGES -> !config.isWeirdnessVanilla();
            //$$ case BASE_3D -> !config.isVanilla(WorldgenSetting.TERRAIN_ROUGHNESS);
            //$$ case OFFSET -> !config.isVanilla(WorldgenSetting.MOUNTAIN_HEIGHT) || !config.isVanilla(WorldgenSetting.OCEAN_DEPTH);
            //$$ case JAGGEDNESS -> !config.isVanilla(WorldgenSetting.MOUNTAIN_HEIGHT);
        //$$ };
        //$$ return changed || plan != null ? new NoiseAxisFunction(axis, function, config, plan) : null;
    //$$ }

    //$$ /** The value at a block column; the plan needs the position, the other transforms only the input value. */
    //$$ float transform(float value, int blockX, int blockZ) {
        //$$ if (this.plan != null) {
            //$$ return (float) switch (this.axis) {
                //$$ case CONTINENTS -> this.plan.continentalness(blockX, blockZ, value);
                //$$ case EROSION -> NoiseTransforms.erosion(this.plan.erosion(blockX, blockZ, value), this.config);
                //$$ default -> this.transform(value);
            //$$ };
        //$$ }
        //$$ return this.transform(value);
    //$$ }

    //$$ float transform(float value) {
        //$$ return (float) switch (this.axis) {
            //$$ case CONTINENTS -> value + NoiseTransforms.oceanBias(this.config);
            //$$ case EROSION -> NoiseTransforms.erosion(value, this.config);
            //$$ case RIDGES -> NoiseTransforms.weirdness(value, this.config);
            //$$ case BASE_3D -> value * this.config.terrainRoughness();
            //$$ case OFFSET -> NoiseTransforms.offset(value, this.config);
            //$$ case JAGGEDNESS -> value * this.config.mountainHeight();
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
    public enum Axis { CONTINENTS, EROSION, RIDGES, BASE_3D, OFFSET, JAGGEDNESS }

    private final Axis axis;
    private final DensityFunction delegate;
    /** The function before any visitor ran. Only legacy (1.0.x) continentalness sampled it; see {@link #compute}. */
    private final DensityFunction unwired;
    private final GenerationConfig config;
    private final double coordinateScale;
    /** The world designer's layout, which drives continentalness and erosion when a design is used. */
    private final WorldPlan plan;

    private NoiseAxisFunction(Axis axis, DensityFunction delegate, DensityFunction unwired, GenerationConfig config, WorldPlan plan) {
        this.axis = axis;
        this.delegate = delegate;
        this.unwired = unwired;
        this.config = config;
        this.plan = plan;
        this.coordinateScale = switch (axis) {
            case CONTINENTS -> config.continentSize();
            case EROSION -> config.isLegacy() ? 1.0 : config.mountainSize();
            case RIDGES -> 1.0 / config.riverFrequency();
            default -> 1.0;
        };
    }

    /** Returns a wrapper for the function, or {@code null} when the active settings leave this axis unchanged. */
    public static DensityFunction create(Axis axis, DensityFunction function) {
        WorldgenRuntime.State state = WorldgenRuntime.active();
        GenerationConfig config = state.config();
        WorldPlan plan = axis == Axis.CONTINENTS || axis == Axis.EROSION ? WorldPlan.of(config, state.seed()) : null;
        boolean current = !config.isLegacy();
        boolean changed = switch (axis) {
            case CONTINENTS -> !config.isLandShapeVanilla();
            case EROSION -> !config.isVanilla(WorldgenSetting.EROSION) || current
                && (!config.isVanilla(WorldgenSetting.MOUNTAIN_AMOUNT) || !config.isVanilla(WorldgenSetting.MOUNTAIN_SIZE));
            case RIDGES -> !config.isWeirdnessVanilla();
            case BASE_3D -> current && !config.isVanilla(WorldgenSetting.TERRAIN_ROUGHNESS);
            case OFFSET -> current && (!config.isVanilla(WorldgenSetting.MOUNTAIN_HEIGHT) || !config.isVanilla(WorldgenSetting.OCEAN_DEPTH));
            case JAGGEDNESS -> current && !config.isVanilla(WorldgenSetting.MOUNTAIN_HEIGHT);
        };
        return changed || plan != null ? new NoiseAxisFunction(axis, function, function, config, plan) : null;
    }

    @Override
    public double compute(FunctionContext context) {
        return switch (this.axis) {
            case CONTINENTS -> {
                if (this.plan != null) {
                    yield this.plan.continentalness(context.blockX(), context.blockZ(), this.delegate.compute(context));
                }
                // 1.0.x sampled the scaled position with the unwired function, whose noises were never seeded.
                // Worlds created then keep that behaviour so newly generated chunks still match the old ones.
                DensityFunction sampler = this.config.isLegacy() ? this.unwired : this.delegate;
                yield this.sampleScaled(sampler, context) + NoiseTransforms.oceanBias(this.config);
            }
            case EROSION -> NoiseTransforms.erosion(this.plan != null
                ? this.plan.erosion(context.blockX(), context.blockZ(), this.delegate.compute(context))
                : this.sampleScaled(this.delegate, context), this.config);
            case RIDGES -> NoiseTransforms.weirdness(this.sampleScaled(this.delegate, context), this.config);
            case BASE_3D -> this.delegate.compute(context) * this.config.terrainRoughness();
            case OFFSET -> NoiseTransforms.offset(this.delegate.compute(context), this.config);
            case JAGGEDNESS -> this.delegate.compute(context) * this.config.mountainHeight();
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
        if (this.coordinateScale != 1.0 || this.axis == Axis.CONTINENTS || this.plan != null) {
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
                case CONTINENTS -> array[i];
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
        };
    }

    @Override
    public double maxValue() {
        return switch (this.axis) {
            case CONTINENTS -> Math.max(this.delegate.maxValue(), 1.3) + NoiseTransforms.OCEAN_BIAS_SCALE;
            case EROSION -> this.delegate.maxValue() + NoiseTransforms.EROSION_BIAS_SCALE + NoiseTransforms.MOUNTAIN_EROSION_SCALE;
            case RIDGES -> this.delegate.maxValue();
            case BASE_3D -> this.delegate.maxValue() * this.config.terrainRoughness();
            case OFFSET -> Math.max(this.delegate.maxValue(), NoiseTransforms.offset(this.delegate.maxValue(), this.config));
            case JAGGEDNESS -> this.delegate.maxValue() * this.config.mountainHeight();
        };
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        // This wrapper only exists in a world's runtime noise graph and is never serialized.
        return this.delegate.codec();
    }
}
//#endif
