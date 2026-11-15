//#if MC < 26.3
// Minecraft 26.3 replaced this part of world generation; see the 26.3 hooks in DensityCompilerMixin.
package com.dafifi.betterworldgen.mixin;

import com.dafifi.betterworldgen.WorldgenRuntime;
import com.dafifi.betterworldgen.worldgen.RandomStateExtension;
import com.dafifi.betterworldgen.worldgen.TerrainDensityFunction;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.RandomState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Wraps the final terrain density of Overworld noise chunks for the ocean depth and mountain controls. */
@Mixin(NoiseChunk.class)
public abstract class NoiseChunkMixin {
    @Unique
    private DensityFunction betterworldgen$continentalnessSampler;
    @Unique
    private WorldgenRuntime.State betterworldgen$state;

    @Redirect(
        method = "<init>",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/RandomState;router()Lnet/minecraft/world/level/levelgen/NoiseRouter;")
    )
    private NoiseRouter betterworldgen$captureRouter(RandomState randomState) {
        NoiseRouter router = randomState.router();
        RandomStateExtension extension = (RandomStateExtension) (Object) randomState;
        if (extension.betterworldgen$isOverworld() && extension.betterworldgen$state().config().needsTerrainWrapper()) {
            this.betterworldgen$continentalnessSampler = router.continents();
            this.betterworldgen$state = extension.betterworldgen$state();
        }
        return router;
    }

    @ModifyArg(
        method = "<init>",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/DensityFunctions;cacheAllInCell(Lnet/minecraft/world/level/levelgen/DensityFunction;)Lnet/minecraft/world/level/levelgen/DensityFunction;"),
        index = 0
    )
    private DensityFunction betterworldgen$wrapFinalDensity(DensityFunction original) {
        return this.betterworldgen$state == null ? original
            : new TerrainDensityFunction(original, this.betterworldgen$continentalnessSampler, this.betterworldgen$state);
    }
}
//#endif
