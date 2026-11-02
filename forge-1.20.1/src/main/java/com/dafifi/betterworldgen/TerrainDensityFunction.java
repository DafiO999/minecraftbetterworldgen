package com.dafifi.betterworldgen;

import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

public final class TerrainDensityFunction implements DensityFunction {
    private final DensityFunction delegate;
    private final DensityFunction directSampler;
    private final DensityFunction continentalnessSampler;

    public TerrainDensityFunction(DensityFunction delegate, DensityFunction continentalnessSampler) {
        this(delegate, delegate, continentalnessSampler);
    }

    private TerrainDensityFunction(DensityFunction delegate, DensityFunction directSampler, DensityFunction continentalnessSampler) {
        this.delegate = delegate;
        this.directSampler = directSampler;
        this.continentalnessSampler = continentalnessSampler;
    }

    @Override
    public double compute(FunctionContext context) {
        WorldgenRuntime.State state = WorldgenRuntime.active();
        GenerationConfig config = state.config();
        double density = this.delegate.compute(context);

        if (config.terrainRoughness() < 0.999 && !config.isVanilla()) {
            int x = context.blockX();
            int y = context.blockY();
            int z = context.blockZ();
            double average = this.directSampler.compute(new SinglePointContext(x, y, z));
            average += this.directSampler.compute(new SinglePointContext(x + 12, y, z));
            average += this.directSampler.compute(new SinglePointContext(x - 12, y, z));
            average += this.directSampler.compute(new SinglePointContext(x, y, z + 12));
            average += this.directSampler.compute(new SinglePointContext(x, y, z - 12));
            average /= 5.0;
            density = density + (average - density) * (1.0 - config.terrainRoughness());
        }

        double continentalness = config.oceanDepth() == 1.0 ? 0.0 : ContinentalnessDensityFunction.sample(
            this.continentalnessSampler, context.blockX(), context.blockY(), context.blockZ(), config
        );
        return GenerationSampler.modifyDensity(
            density, context.blockX(), context.blockY(), context.blockZ(), continentalness, config, state.seed()
        );
    }

    @Override
    public void fillArray(double[] array, ContextProvider contextProvider) {
        contextProvider.fillAllDirectly(array, this);
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return new TerrainDensityFunction(this.delegate.mapAll(visitor), this.directSampler, this.continentalnessSampler);
    }

    @Override
    public double minValue() {
        return this.delegate.minValue() - 2.0;
    }

    @Override
    public double maxValue() {
        return this.delegate.maxValue() + 2.0;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        // This wrapper exists only in the runtime noise graph; serializing its delegate is correct.
        return this.delegate.codec();
    }
}
