//#if MC < 26.3
// Minecraft 26.3 replaced this part of world generation; see the 26.3 hooks in DensityCompilerMixin.
package com.dafifi.betterworldgen.mixin;

import com.dafifi.betterworldgen.WorldgenRuntime;
import com.dafifi.betterworldgen.worldgen.ClimateSamplerExtension;
import com.dafifi.betterworldgen.worldgen.OverworldHooks;
import com.dafifi.betterworldgen.worldgen.RandomStateExtension;
import net.minecraft.core.HolderGetter;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Remembers which settings a noise router was built with and whether it is an Overworld-style router, and has the
 * climate sampler of an Overworld-style router report the climate adjusted for the biome controls.
 */
@Mixin(RandomState.class)
public abstract class RandomStateMixin implements RandomStateExtension {
    @Shadow
    @Final
    private Climate.Sampler sampler;
    @Unique
    private WorldgenRuntime.State betterworldgen$state = WorldgenRuntime.State.VANILLA;
    @Unique
    private boolean betterworldgen$overworld;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void betterworldgen$captureState(NoiseGeneratorSettings settings, HolderGetter<NormalNoise.NoiseParameters> noises,
        long seed, CallbackInfo ci) {
        this.betterworldgen$state = WorldgenRuntime.active();
        this.betterworldgen$overworld = OverworldHooks.isOverworldLike(settings.noiseRouter());
        if (!this.betterworldgen$state.config().isVanilla() && OverworldHooks.hasOverworldClimate(settings.noiseRouter())) {
            // Only a router that reads vanilla's own continentalness still needs the land-shape controls applied for
            // biomes: the terrain reads it through the transformed spline inputs, the climate sampler unchanged.
            ((ClimateSamplerExtension) (Object) this.sampler).betterworldgen$adjust(this.betterworldgen$state,
                this.betterworldgen$overworld);
        }
    }

    @Override
    public WorldgenRuntime.State betterworldgen$state() {
        return this.betterworldgen$state;
    }

    @Override
    public boolean betterworldgen$isOverworld() {
        return this.betterworldgen$overworld;
    }
}
//#endif
