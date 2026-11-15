//#if MC < 26.3
// Minecraft 26.3 replaced this part of world generation; see the 26.3 hooks in DensityCompilerMixin.
package com.dafifi.betterworldgen.mixin;

import com.dafifi.betterworldgen.worldgen.OverworldHooks;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Transforms references to vanilla's Overworld erosion, ridges and 3D noise. These feed both the terrain and the
 * climate sampler, so biomes see exactly the values the terrain was built from.
 */
@Mixin(DensityFunctions.HolderHolder.class)
public abstract class HolderHolderMixin {
    //#if MC >= 26.2
    //$$ @Inject(method = "mapChildren", at = @At("HEAD"), cancellable = true)
    //$$ private void betterworldgen$wrapReference(DensityFunction.Visitor visitor, CallbackInfoReturnable<DensityFunction> cir) {
    //$$     DensityFunctions.HolderHolder self = (DensityFunctions.HolderHolder) (Object) this;
    //$$     DensityFunction wrapped = OverworldHooks.wrapReference(self.function());
    //$$     if (wrapped != null) cir.setReturnValue(wrapped.mapChildren(visitor));
    //$$ }
    //#else
    @Inject(method = "mapAll", at = @At("HEAD"), cancellable = true)
    private void betterworldgen$wrapReference(DensityFunction.Visitor visitor, CallbackInfoReturnable<DensityFunction> cir) {
        DensityFunctions.HolderHolder self = (DensityFunctions.HolderHolder) (Object) this;
        DensityFunction wrapped = OverworldHooks.wrapReference(self.function());
        if (wrapped != null) cir.setReturnValue(wrapped.mapAll(visitor));
    }
    //#endif
}
//#endif
