package com.dafifi.betterworldgen;

import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Changes the continentalness coordinate before vanilla's terrain splines evaluate it.
 * This preserves vanilla cave, aquifer, surface, and bedrock behavior.
 */
public final class ContinentalnessDensityFunction implements DensityFunction {
    private static final double OCEAN_BIAS_SCALE = 0.32;

    private final DensityFunction delegate;
    private final DensityFunction directSampler;

    public ContinentalnessDensityFunction(DensityFunction delegate) {
        this(delegate, delegate);
    }

    private ContinentalnessDensityFunction(DensityFunction delegate, DensityFunction directSampler) {
        this.delegate = delegate;
        this.directSampler = directSampler;
    }

    @Override
    public double compute(FunctionContext context) {
        WorldgenRuntime.State state = WorldgenRuntime.active();
        GenerationConfig config = state.config();
        if (config.oceanAmount() == 1.0 && config.continentSize() == 1.0) {
            return this.delegate.compute(context);
        }
        return sample(this.directSampler, context.blockX(), context.blockY(), context.blockZ(), config);
    }

    public static double sample(DensityFunction sampler, int x, int y, int z, GenerationConfig config) {
        int sampleX = scaledCoordinate(x, config.continentSize());
        int sampleZ = scaledCoordinate(z, config.continentSize());
        double continentalness = sampler.compute(new SinglePointContext(sampleX, y, sampleZ));
        return continentalness + oceanBias(config);
    }

    public static double oceanBias(GenerationConfig config) {
        return (1.0 - config.oceanAmount()) * OCEAN_BIAS_SCALE;
    }

    private static int scaledCoordinate(int coordinate, double scale) {
        return (int)Math.round(coordinate / scale);
    }

    @Override
    public void fillArray(double[] array, ContextProvider contextProvider) {
        contextProvider.fillAllDirectly(array, this);
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return new ContinentalnessDensityFunction(this.delegate.mapAll(visitor), this.directSampler);
    }

    @Override
    public double minValue() {
        return this.delegate.minValue() - OCEAN_BIAS_SCALE;
    }

    @Override
    public double maxValue() {
        return this.delegate.maxValue() + OCEAN_BIAS_SCALE;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return this.delegate.codec();
    }
}
