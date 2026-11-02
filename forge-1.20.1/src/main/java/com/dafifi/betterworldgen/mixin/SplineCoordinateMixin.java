package com.dafifi.betterworldgen.mixin;

import com.dafifi.betterworldgen.ContinentalnessDensityFunction;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseRouterData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DensityFunctions.Spline.Coordinate.class)
public abstract class SplineCoordinateMixin {
    @Inject(method = "mapAll", at = @At("HEAD"), cancellable = true)
    private void betterworldgen$wrapContinentalness(DensityFunction.Visitor visitor,
        CallbackInfoReturnable<DensityFunctions.Spline.Coordinate> cir) {
        DensityFunctions.Spline.Coordinate self = (DensityFunctions.Spline.Coordinate)(Object)this;
        Optional<ResourceKey<DensityFunction>> key = self.function().unwrapKey();
        if (key.isEmpty() || (key.get() != NoiseRouterData.CONTINENTS && key.get() != NoiseRouterData.CONTINENTS_LARGE)) {
            return;
        }

        DensityFunction wrapped = new ContinentalnessDensityFunction(self.function().value()).mapAll(visitor);
        cir.setReturnValue(new DensityFunctions.Spline.Coordinate(new Holder.Direct<>(wrapped)));
    }
}
