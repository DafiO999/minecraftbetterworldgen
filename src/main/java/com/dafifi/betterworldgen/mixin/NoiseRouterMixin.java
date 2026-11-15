//#if MC >= 26.3
//$$ package com.dafifi.betterworldgen.mixin;

//$$ import com.dafifi.betterworldgen.worldgen.ClimateFunction;
//$$ import net.minecraft.world.level.levelgen.NoiseRouter;
//$$ import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
//$$ import org.spongepowered.asm.mixin.Mixin;
//$$ import org.spongepowered.asm.mixin.injection.At;
//$$ import org.spongepowered.asm.mixin.injection.ModifyArg;

//$$ /** Minecraft 26.3+: biome-only climate adjustments, applied where the climate sampler picks up its inputs. */
//$$ @Mixin(NoiseRouter.class)
//$$ public abstract class NoiseRouterMixin {
    //$$ @org.spongepowered.asm.mixin.Unique
    //$$ private static final String GET = "Lnet/minecraft/world/level/levelgen/densityfunction/DensitySamplerSet;get(Lnet/minecraft/world/level/levelgen/densityfunction/DensityFunction;)Lnet/minecraft/world/level/levelgen/densityfunction/DensitySampler$Bound;";

    //$$ @ModifyArg(method = "createClimateSampler", at = @At(value = "INVOKE", target = GET, ordinal = 0), index = 0)
    //$$ private DensityFunction betterworldgen$temperature(DensityFunction function) {
        //$$ return ClimateFunction.wrap(ClimateFunction.Kind.TEMPERATURE, function);
    //$$ }

    //$$ @ModifyArg(method = "createClimateSampler", at = @At(value = "INVOKE", target = GET, ordinal = 1), index = 0)
    //$$ private DensityFunction betterworldgen$humidity(DensityFunction function) {
        //$$ return ClimateFunction.wrap(ClimateFunction.Kind.HUMIDITY, function);
    //$$ }

    //$$ @ModifyArg(method = "createClimateSampler", at = @At(value = "INVOKE", target = GET, ordinal = 2), index = 0)
    //$$ private DensityFunction betterworldgen$continentalness(DensityFunction function) {
        //$$ return ClimateFunction.wrap(ClimateFunction.Kind.BEACH, function);
    //$$ }
//$$ }
//#endif
