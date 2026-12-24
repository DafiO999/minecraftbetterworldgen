//#if MC < 26.3
// Minecraft 26.3 replaced this part of world generation; see the 26.3 hooks in NoiseRouterMixin and DensityCompilerMixin.
package com.dafifi.betterworldgen.mixin;

import com.dafifi.betterworldgen.WorldgenRuntime;
import com.dafifi.betterworldgen.worldgen.ClimateSamplerExtension;
import com.dafifi.betterworldgen.worldgen.GenerationSampler;
import net.minecraft.world.level.biome.Climate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Adjusts the climate that an Overworld climate sampler reports, for the biome controls. Every biome source asks the
 * world's sampler (vanilla's multi-noise source, TerraBlender's regions, Lithostitched's biome injectors), and so does
 * the world spawn search, so all of them see the same adjusted climate and biomes keep following the terrain.
 * {@link RandomStateMixin} turns this on for Overworld-style noise routers only, and {@link NoiseChunkMixin} for the
 * samplers that place the biomes of generated chunks.
 */
@Mixin(Climate.Sampler.class)
public abstract class ClimateSamplerMixin implements ClimateSamplerExtension {
    @Unique
    private WorldgenRuntime.State betterworldgen$state;
    @Unique
    private boolean betterworldgen$landShape;
    /** The same sampler without the adjustments, which the adjustments read. */
    @Unique
    private Climate.Sampler betterworldgen$raw;
    /** Reads climate away from the sampled position. A chunk's sampler rounds it to 4 blocks inside its own chunk. */
    @Unique
    private Climate.Sampler betterworldgen$distant;

    @Override
    public void betterworldgen$adjust(WorldgenRuntime.State state, boolean landShape) {
        this.betterworldgen$raw = this.betterworldgen$unadjusted();
        this.betterworldgen$distant = this.betterworldgen$raw;
        this.betterworldgen$landShape = landShape;
        this.betterworldgen$state = state;
    }

    @Override
    public void betterworldgen$adjustLike(Climate.Sampler world) {
        ClimateSamplerMixin other = (ClimateSamplerMixin) (Object) world;
        if (other.betterworldgen$state == null) return;
        this.betterworldgen$raw = this.betterworldgen$unadjusted();
        this.betterworldgen$distant = other.betterworldgen$raw;
        this.betterworldgen$landShape = other.betterworldgen$landShape;
        this.betterworldgen$state = other.betterworldgen$state;
    }

    @Unique
    private Climate.Sampler betterworldgen$unadjusted() {
        Climate.Sampler self = (Climate.Sampler) (Object) this;
        return new Climate.Sampler(self.temperature(), self.humidity(), self.continentalness(), self.erosion(), self.depth(),
            self.weirdness(), self.spawnTarget());
    }

    @Inject(method = "sample(III)Lnet/minecraft/world/level/biome/Climate$TargetPoint;", at = @At("HEAD"), cancellable = true)
    private void betterworldgen$sampleAdjusted(int x, int y, int z, CallbackInfoReturnable<Climate.TargetPoint> cir) {
        WorldgenRuntime.State state = this.betterworldgen$state;
        if (state != null) {
            cir.setReturnValue(GenerationSampler.sampleClimate(this.betterworldgen$raw, this.betterworldgen$distant, x, y, z,
                state, this.betterworldgen$landShape));
        }
    }
}
//#endif
