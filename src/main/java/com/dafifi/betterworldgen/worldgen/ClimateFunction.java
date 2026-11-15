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
 //$$ * Minecraft 26.3+: biome-only adjustments applied to the inputs of the climate sampler (temperature, humidity and the
 //$$ * beach band of continentalness). A record, so the compiler's sampler cache recognises equal wrappers.
 //$$ */
//$$ public record ClimateFunction(Kind kind, DensityFunction input, GenerationConfig config) implements DensityFunction {
    //$$ public enum Kind { TEMPERATURE, HUMIDITY, BEACH }

    //$$ /** Wraps a climate input for the active settings, or returns it unchanged. */
    //$$ public static DensityFunction wrap(Kind kind, DensityFunction input) {
        //$$ GenerationConfig config = WorldgenRuntime.active().config();
        //$$ boolean changed = switch (kind) {
            //$$ case TEMPERATURE -> !config.isVanilla(WorldgenSetting.TEMPERATURE) || !config.isVanilla(WorldgenSetting.CLIMATE_REGION_SIZE);
            //$$ case HUMIDITY -> !config.isVanilla(WorldgenSetting.HUMIDITY) || !config.isVanilla(WorldgenSetting.CLIMATE_REGION_SIZE);
            //$$ case BEACH -> !config.isVanilla(WorldgenSetting.BEACH_WIDTH);
        //$$ };
        //$$ return changed ? new ClimateFunction(kind, input, config) : input;
    //$$ }

    //$$ float transform(float value) {
        //$$ return (float) switch (this.kind) {
            //$$ case TEMPERATURE -> value + this.config.temperature() * 0.65;
            //$$ case HUMIDITY -> value + this.config.humidity() * 0.65;
            //$$ case BEACH -> NoiseTransforms.beachContinentalness(value, this.config);
        //$$ };
    //$$ }

    //$$ double coordinateScale() {
        //$$ return this.kind == Kind.BEACH ? 1.0 : this.config.climateRegionSize();
    //$$ }

    //$$ @Override
    //$$ public DensitySampler compileSampler(CompileContext context) {
        //$$ return new Sampler(this, this.input.compileSampler(context));
    //$$ }

    //$$ @Override
    //$$ public DensityFunction rewriteChildren(DfRewriteRule rule) {
        //$$ DensityFunction rewritten = rule.rewrite(this.input);
        //$$ return rewritten == this.input ? this : new ClimateFunction(this.kind, rewritten, this.config);
    //$$ }

    //$$ @Override
    //$$ public Interval range() {
        //$$ return Interval.mapMonotonic(this.input.range(), this::transform);
    //$$ }

    //$$ @Override
    //$$ public @Axes int domainAxes() {
        //$$ return this.input.domainAxes();
    //$$ }

    //$$ @Override
    //$$ public MapCodec<? extends DensityFunction> codec() {
        //$$ return this.input.codec();
    //$$ }

    //$$ private record Sampler(ClimateFunction function, DensitySampler input) implements DensitySampler {
        //$$ @Override
        //$$ public float sampleValue(SamplerContext context, int blockX, int blockY, int blockZ) {
            //$$ double scale = this.function.coordinateScale();
            //$$ float value = scale == 1.0 ? this.input.sampleValue(context, blockX, blockY, blockZ)
                //$$ : this.input.sampleValue(context, NoiseTransforms.scaledCoordinate(blockX, scale), blockY,
                    //$$ NoiseTransforms.scaledCoordinate(blockZ, scale));
            //$$ return this.function.transform(value);
        //$$ }

        //$$ @Override
        //$$ public void sampleVolume(SamplerContext context, DensityBuffer outputBuffer, DensityVolume volume) {
            //$$ if (this.function.coordinateScale() != 1.0) {
                //$$ DensitySampler.sampleVolumeNaive(context, outputBuffer, volume, this);
                //$$ return;
            //$$ }
            //$$ this.input.sampleVolume(context, outputBuffer, volume);
            //$$ for (int i = 0; i < outputBuffer.size(); i++) outputBuffer.set(i, this.function.transform(outputBuffer.get(i)));
        //$$ }
    //$$ }
//$$ }
//#endif
