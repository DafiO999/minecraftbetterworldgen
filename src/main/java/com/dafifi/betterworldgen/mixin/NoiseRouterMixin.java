//#if MC >= 26.3
//$$ package com.dafifi.betterworldgen.mixin;

//$$ import com.dafifi.betterworldgen.worldgen.ClimateFunction;
//$$ import com.dafifi.betterworldgen.worldgen.OverworldHooks;
//$$ import net.minecraft.world.level.levelgen.NoiseRouter;
//$$ import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
//$$ import org.spongepowered.asm.mixin.Mixin;
//$$ import org.spongepowered.asm.mixin.injection.At;
//$$ import org.spongepowered.asm.mixin.injection.ModifyArg;

//$$ /**
 //$$ * Minecraft 26.3+: biome-only climate adjustments, applied where the climate sampler picks up its inputs. Every
 //$$ * dimension's router passes through here, so only Overworld-style routers are adjusted.
 //$$ */
//$$ @Mixin(NoiseRouter.class)
//$$ public abstract class NoiseRouterMixin {
    //$$ @org.spongepowered.asm.mixin.Unique
    //$$ private static final String GET = "Lnet/minecraft/world/level/levelgen/densityfunction/DensitySamplerSet;get(Lnet/minecraft/world/level/levelgen/densityfunction/DensityFunction;)Lnet/minecraft/world/level/levelgen/densityfunction/DensitySampler$Bound;";

    //$$ /** 0 until checked, then 1 for an Overworld-style router and 2 for any other. Routers never change once loaded. */
    //$$ @org.spongepowered.asm.mixin.Unique
    //$$ private volatile byte betterworldgen$climateKind;

    //$$ @org.spongepowered.asm.mixin.Unique
    //$$ private boolean betterworldgen$overworldClimate() {
        //$$ byte kind = this.betterworldgen$climateKind;
        //$$ if (kind == 0) {
            //$$ kind = OverworldHooks.hasOverworldClimate((NoiseRouter) (Object) this) ? (byte) 1 : (byte) 2;
            //$$ this.betterworldgen$climateKind = kind;
        //$$ }
        //$$ return kind == 1;
    //$$ }

    //$$ @ModifyArg(method = "createClimateSampler", at = @At(value = "INVOKE", target = GET, ordinal = 0), index = 0)
    //$$ private DensityFunction betterworldgen$temperature(DensityFunction function) {
        //$$ return this.betterworldgen$overworldClimate() ? ClimateFunction.wrap(ClimateFunction.Kind.TEMPERATURE, function) : function;
    //$$ }

    //$$ @ModifyArg(method = "createClimateSampler", at = @At(value = "INVOKE", target = GET, ordinal = 1), index = 0)
    //$$ private DensityFunction betterworldgen$humidity(DensityFunction function) {
        //$$ return this.betterworldgen$overworldClimate() ? ClimateFunction.wrap(ClimateFunction.Kind.HUMIDITY, function) : function;
    //$$ }

    //$$ @ModifyArg(method = "createClimateSampler", at = @At(value = "INVOKE", target = GET, ordinal = 2), index = 0)
    //$$ private DensityFunction betterworldgen$continentalness(DensityFunction function) {
        //$$ return this.betterworldgen$overworldClimate() ? ClimateFunction.wrap(ClimateFunction.Kind.BEACH, function) : function;
    //$$ }
//$$ }
//#endif
