//#if MC >= 26.3
//$$ package com.dafifi.betterworldgen.mixin;

//$$ import net.minecraft.core.Holder;
//$$ import net.minecraft.world.level.levelgen.SpawnTargetPoint;
//$$ import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
//$$ import net.minecraft.world.level.levelgen.densityfunction.DensityFunctions;
//$$ import org.spongepowered.asm.mixin.Mixin;
//$$ import org.spongepowered.asm.mixin.injection.At;
//$$ import org.spongepowered.asm.mixin.injection.Redirect;

//$$ /**
 //$$ * Minecraft 26.3+: the world spawn search samples the bare functions behind its references, which DensityCompilerMixin
 //$$ * cannot recognise, so it looked for land where vanilla would have it. Sampling the references instead lets it see
 //$$ * the land this world really has.
 //$$ */
//$$ @Mixin(SpawnTargetPoint.class)
//$$ public abstract class SpawnTargetPointMixin {
    //$$ @Redirect(method = "sampleFitness", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/Holder;value()Ljava/lang/Object;"))
    //$$ private Object betterworldgen$keepReference(Holder<DensityFunction> function) {
        //$$ return new DensityFunctions.HolderHolder(function);
    //$$ }
//$$ }
//#endif
