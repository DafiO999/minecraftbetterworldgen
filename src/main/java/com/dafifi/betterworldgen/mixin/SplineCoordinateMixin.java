//#if MC < 26.3
// Minecraft 26.3 replaced this part of world generation; see the 26.3 hooks in DensityCompilerMixin.
package com.dafifi.betterworldgen.mixin;

import com.dafifi.betterworldgen.worldgen.OverworldHooks;
import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Transforms the continentalness, erosion and ridges inputs of vanilla's Overworld terrain splines. */
@Mixin(DensityFunctions.Spline.Coordinate.class)
public abstract class SplineCoordinateMixin {
    //#if MC >= 26.2
    //$$ @Inject(method = "mapChildren", at = @At("HEAD"), cancellable = true)
    //$$ private void betterworldgen$wrapCoordinate(DensityFunction.Visitor visitor,
    //$$     CallbackInfoReturnable<DensityFunctions.Spline.Coordinate> cir) {
    //$$     DensityFunctions.Spline.Coordinate self = (DensityFunctions.Spline.Coordinate) (Object) this;
    //$$     if (!(self.function() instanceof DensityFunctions.HolderHolder holder)) return;
    //$$     DensityFunction wrapped = OverworldHooks.wrapSplineCoordinate(holder.function());
    //$$     if (wrapped != null) cir.setReturnValue(new DensityFunctions.Spline.Coordinate(visitor.apply(wrapped)));
    //$$ }
    //#else
    @Inject(method = "mapAll", at = @At("HEAD"), cancellable = true)
    private void betterworldgen$wrapCoordinate(DensityFunction.Visitor visitor,
        CallbackInfoReturnable<DensityFunctions.Spline.Coordinate> cir) {
        DensityFunctions.Spline.Coordinate self = (DensityFunctions.Spline.Coordinate) (Object) this;
        DensityFunction wrapped = OverworldHooks.wrapSplineCoordinate(self.function());
        if (wrapped != null) cir.setReturnValue(new DensityFunctions.Spline.Coordinate(Holder.direct(wrapped.mapAll(visitor))));
    }
    //#endif
}
//#endif
