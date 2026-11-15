//#if MC >= 26.3
//$$ package com.dafifi.betterworldgen.mixin;

//$$ import com.dafifi.betterworldgen.worldgen.OverworldHooks;
//$$ import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
//$$ import net.minecraft.world.level.levelgen.densityfunction.DensityFunctions;
//$$ import net.minecraft.world.level.levelgen.densityfunction.DfRewriteRule;
//$$ import org.spongepowered.asm.mixin.Mixin;
//$$ import org.spongepowered.asm.mixin.injection.At;
//$$ import org.spongepowered.asm.mixin.injection.Redirect;

//$$ /**
 //$$ * Minecraft 26.3+: the density function compiler inlines named references (e.g. {@code overworld/erosion}) in its
 //$$ * optimizer rule. Wrapping them there transforms both the terrain and the climate sampler that read them.
 //$$ */
//$$ @Mixin(targets = "net.minecraft.world.level.levelgen.densityfunction.DensityFunctionCompiler$1")
//$$ public abstract class DensityCompilerMixin {
    //$$ @Redirect(
        //$$ method = "rewrite",
        //$$ at = @At(value = "INVOKE", ordinal = 0,
            //$$ target = "Lnet/minecraft/world/level/levelgen/densityfunction/DfRewriteRule;rewrite(Lnet/minecraft/world/level/levelgen/densityfunction/DensityFunction;)Lnet/minecraft/world/level/levelgen/densityfunction/DensityFunction;")
    //$$ )
    //$$ private DensityFunction betterworldgen$inlineReference(DfRewriteRule inline, DensityFunction function) {
        //$$ if (function instanceof DensityFunctions.HolderHolder holder) {
            //$$ DensityFunction wrapped = OverworldHooks.wrapCompiledReference(holder.function());
            //$$ if (wrapped != null) return wrapped;
        //$$ }
        //$$ return inline.rewrite(function);
    //$$ }
//$$ }
//#endif
