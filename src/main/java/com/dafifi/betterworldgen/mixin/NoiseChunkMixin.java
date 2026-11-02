package com.dafifi.betterworldgen.mixin;

import com.dafifi.betterworldgen.TerrainDensityFunction;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.NoiseSettings;
import net.minecraft.world.level.levelgen.RandomState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(NoiseChunk.class)
public abstract class NoiseChunkMixin {
    @Shadow @Final
    private NoiseSettings noiseSettings;

    @Unique
    private DensityFunction betterworldgen$continentalnessSampler;

    @Redirect(
        method = "<init>",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/RandomState;router()Lnet/minecraft/world/level/levelgen/NoiseRouter;")
    )
    private NoiseRouter betterworldgen$captureContinentalness(RandomState randomState) {
        NoiseRouter router = randomState.router();
        this.betterworldgen$continentalnessSampler = router.continents();
        return router;
    }

    @ModifyArg(
        method = "<init>",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/DensityFunctions;cacheAllInCell(Lnet/minecraft/world/level/levelgen/DensityFunction;)Lnet/minecraft/world/level/levelgen/DensityFunction;"),
        index = 0
    )
    private DensityFunction betterworldgen$wrapFinalDensity(DensityFunction original) {
        // These controls are intentionally Overworld-only.
        return this.noiseSettings.minY() == -64 && this.noiseSettings.height() == 384
            ? new TerrainDensityFunction(original, this.betterworldgen$continentalnessSampler)
            : original;
    }
}
