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
 //$$ * beach band of continentalness). The settings are read when the wrapper is compiled, which always happens with the
 //$$ * owning world's settings installed (see DensityCompilerStateMixin), so the wrapper itself carries none. A record, so
 //$$ * the compiler's sampler cache recognises equal wrappers.
 //$$ */
//$$ public record ClimateFunction(Kind kind, DensityFunction input) implements DensityFunction {
    //$$ public enum Kind { TEMPERATURE, HUMIDITY, BEACH }

    //$$ public static DensityFunction wrap(Kind kind, DensityFunction input) {
        //$$ return new ClimateFunction(kind, input);
    //$$ }

    //$$ private static GenerationConfig config() {
        //$$ return WorldgenRuntime.active().config();
    //$$ }

    //$$ private boolean changes(GenerationConfig config) {
        //$$ return switch (this.kind) {
            //$$ case TEMPERATURE -> !config.isVanilla(WorldgenSetting.TEMPERATURE) || !config.isVanilla(WorldgenSetting.CLIMATE_REGION_SIZE);
            //$$ case HUMIDITY -> !config.isVanilla(WorldgenSetting.HUMIDITY) || !config.isVanilla(WorldgenSetting.CLIMATE_REGION_SIZE);
            //$$ case BEACH -> !config.isVanilla(WorldgenSetting.BEACH_WIDTH);
        //$$ };
    //$$ }

    //$$ static float transform(Kind kind, GenerationConfig config, float value) {
        //$$ return (float) switch (kind) {
            //$$ case TEMPERATURE -> value + config.temperature() * 0.65;
            //$$ case HUMIDITY -> value + config.humidity() * 0.65;
            //$$ case BEACH -> NoiseTransforms.beachContinentalness(value, config);
        //$$ };
    //$$ }

    //$$ @Override
    //$$ public DensitySampler compileSampler(CompileContext context) {
        //$$ GenerationConfig config = config();
        //$$ DensitySampler input = this.input.compileSampler(context);
        //$$ if (!this.changes(config)) return input;
        //$$ double scale = this.kind == Kind.BEACH ? 1.0 : config.climateRegionSize();
        //$$ return new Sampler(this.kind, config, scale, input);
    //$$ }

    //$$ @Override
    //$$ public DensityFunction rewriteChildren(DfRewriteRule rule) {
        //$$ DensityFunction rewritten = rule.rewrite(this.input);
        //$$ return rewritten == this.input ? this : new ClimateFunction(this.kind, rewritten);
    //$$ }

    //$$ @Override
    //$$ public Interval range() {
        //$$ GenerationConfig config = config();
        //$$ return Interval.mapMonotonic(this.input.range(), value -> transform(this.kind, config, value));
    //$$ }

    //$$ @Override
    //$$ public @Axes int domainAxes() {
        //$$ return this.input.domainAxes();
    //$$ }

    //$$ @Override
    //$$ public MapCodec<? extends DensityFunction> codec() {
        //$$ return this.input.codec();
    //$$ }

    //$$ private record Sampler(Kind kind, GenerationConfig config, double scale, DensitySampler input) implements DensitySampler {
        //$$ @Override
        //$$ public float sampleValue(SamplerContext context, int blockX, int blockY, int blockZ) {
            //$$ float value = this.scale == 1.0 ? this.input.sampleValue(context, blockX, blockY, blockZ)
                //$$ : this.input.sampleValue(context, NoiseTransforms.scaledCoordinate(blockX, this.scale), blockY,
                    //$$ NoiseTransforms.scaledCoordinate(blockZ, this.scale));
            //$$ return transform(this.kind, this.config, value);
        //$$ }

        //$$ @Override
        //$$ public void sampleVolume(SamplerContext context, DensityBuffer outputBuffer, DensityVolume volume) {
            //$$ if (this.scale != 1.0) {
                //$$ DensitySampler.sampleVolumeNaive(context, outputBuffer, volume, this);
                //$$ return;
            //$$ }
            //$$ this.input.sampleVolume(context, outputBuffer, volume);
            //$$ for (int i = 0; i < outputBuffer.size(); i++) outputBuffer.set(i, transform(this.kind, this.config, outputBuffer.get(i)));
        //$$ }
    //$$ }
//$$ }
//#endif
