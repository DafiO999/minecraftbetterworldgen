//#if MC < 26.3
// Minecraft 26.3 replaced this part of world generation; see the 26.3 hooks in DensityCompilerMixin.
package com.dafifi.betterworldgen.mixin;

import com.dafifi.betterworldgen.WorldgenRuntime;
import com.dafifi.betterworldgen.worldgen.GenerationSampler;
import net.minecraft.world.level.biome.Climate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Vanilla picks the world spawn from raw climate values. Using the modified values keeps spawn on land that actually
 * exists in a world with different oceans or continents.
 */
@Mixin(targets = "net.minecraft.world.level.biome.Climate$SpawnFinder")
public abstract class SpawnFinderMixin {
    @Redirect(
        method = "getSpawnPositionAndFitness",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/biome/Climate$Sampler;sample(III)Lnet/minecraft/world/level/biome/Climate$TargetPoint;")
    )
    private static Climate.TargetPoint betterworldgen$sampleClimate(Climate.Sampler sampler, int x, int y, int z) {
        return GenerationSampler.sampleClimate(sampler, x, y, z, WorldgenRuntime.active().config());
    }
}
//#endif
