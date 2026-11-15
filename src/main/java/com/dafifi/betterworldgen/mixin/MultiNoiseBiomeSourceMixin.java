//#if MC < 26.3
// Minecraft 26.3 replaced this part of world generation; see the 26.3 hooks in DensityCompilerMixin.
package com.dafifi.betterworldgen.mixin;

import com.dafifi.betterworldgen.WorldgenRuntime;
import com.dafifi.betterworldgen.worldgen.GenerationSampler;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(MultiNoiseBiomeSource.class)
public abstract class MultiNoiseBiomeSourceMixin {
    @Redirect(
        method = "getNoiseBiome(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/biome/Climate$Sampler;sample(III)Lnet/minecraft/world/level/biome/Climate$TargetPoint;")
    )
    private Climate.TargetPoint betterworldgen$sampleClimate(Climate.Sampler sampler, int x, int y, int z) {
        MultiNoiseBiomeSource self = (MultiNoiseBiomeSource) (Object) this;
        if (!self.stable(MultiNoiseBiomeSourceParameterLists.OVERWORLD)) return sampler.sample(x, y, z);
        return GenerationSampler.sampleClimate(sampler, x, y, z, WorldgenRuntime.active().config());
    }
}
//#endif
