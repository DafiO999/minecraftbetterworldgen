//#if MC < 26.3
// Minecraft 26.3 replaced this part of world generation; see the 26.3 hooks in DensityCompilerMixin.
package com.dafifi.betterworldgen.worldgen;

import com.dafifi.betterworldgen.GenerationConfig;
import com.dafifi.betterworldgen.WorldgenRuntime;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Algorithm 1 (mod 1.0.x) only: wraps the Overworld's final density inside one noise chunk to apply the ocean depth,
 * mountain and roughness controls exactly as they were applied when those worlds were created.
 * A noise chunk is only used by one thread, so the per-column values are cached in plain fields.
 */
public final class TerrainDensityFunction implements DensityFunction {
    private final DensityFunction delegate;
    /** Legacy smoothing sampled the final density without the chunk's caches; kept for 1.0.x worlds. */
    private final DensityFunction directSampler;
    private final DensityFunction continentalnessSampler;
    private final WorldgenRuntime.State state;

    private int cachedX = Integer.MIN_VALUE;
    private int cachedZ = Integer.MIN_VALUE;
    private double cachedOceanFactor;
    private double cachedMountainDifference;

    public TerrainDensityFunction(DensityFunction delegate, DensityFunction continentalnessSampler, WorldgenRuntime.State state) {
        this(delegate, delegate, continentalnessSampler, state);
    }

    private TerrainDensityFunction(DensityFunction delegate, DensityFunction directSampler, DensityFunction continentalnessSampler,
        WorldgenRuntime.State state) {
        this.delegate = delegate;
        this.directSampler = directSampler;
        this.continentalnessSampler = continentalnessSampler;
        this.state = state;
    }

    @Override
    public double compute(FunctionContext context) {
        GenerationConfig config = this.state.config();
        int x = context.blockX();
        int y = context.blockY();
        int z = context.blockZ();
        double density = this.delegate.compute(context);

        if (config.isLegacy() && config.terrainRoughness() < 0.999) {
            density = GenerationSampler.legacySmooth(this.directSampler, density, x, y, z, config);
        }

        if (x != this.cachedX || z != this.cachedZ) {
            this.cachedX = x;
            this.cachedZ = z;
            this.cachedOceanFactor = config.isVanilla(com.dafifi.betterworldgen.WorldgenSetting.OCEAN_DEPTH) ? 0.0
                : GenerationSampler.oceanFactor(this.continentalness(x, z, config));
            this.cachedMountainDifference = config.areMountainsVanilla() ? 0.0
                : GenerationSampler.mountainDifference(this.state.seed(), x, z, config);
        }
        return GenerationSampler.modifyDensity(density, x, y, z, this.cachedOceanFactor, this.cachedMountainDifference,
            config, this.state.seed());
    }

    private double continentalness(int x, int z, GenerationConfig config) {
        double value = this.continentalnessSampler.compute(new SinglePointContext(
            NoiseTransforms.scaledCoordinate(x, config.continentSize()), 0, NoiseTransforms.scaledCoordinate(z, config.continentSize())));
        return value + NoiseTransforms.oceanBias(config);
    }

    @Override
    public void fillArray(double[] array, ContextProvider contextProvider) {
        contextProvider.fillAllDirectly(array, this);
    }

    //#if MC >= 26.2
    //$$ @Override
    //$$ public DensityFunction mapChildren(Visitor visitor) {
    //$$     return new TerrainDensityFunction(visitor.apply(this.delegate), this.directSampler, this.continentalnessSampler, this.state);
    //$$ }
    //#else
    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new TerrainDensityFunction(this.delegate.mapAll(visitor), this.directSampler,
            this.continentalnessSampler, this.state));
    }
    //#endif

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
        // This wrapper exists only in the runtime noise graph and is never serialized.
        return this.delegate.codec();
    }
}
//#endif
