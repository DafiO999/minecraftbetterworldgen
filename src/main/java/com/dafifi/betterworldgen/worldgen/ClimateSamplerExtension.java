package com.dafifi.betterworldgen.worldgen;

import com.dafifi.betterworldgen.WorldgenRuntime;
import net.minecraft.world.level.biome.Climate;

/** Added to {@code Climate.Sampler} by a mixin before Minecraft 26.3. */
public interface ClimateSamplerExtension {
    /**
     * Makes this sampler report the climate adjusted for {@code state}'s biome controls. {@code landShape} says whether
     * its continentalness is vanilla's raw noise, to which the land-shape controls still have to be applied.
     */
    void betterworldgen$adjust(WorldgenRuntime.State state, boolean landShape);

    /**
     * Gives this sampler, which caches the columns of one chunk, the adjustments of the world's own sampler. Does nothing
     * if that sampler isn't adjusted.
     */
    void betterworldgen$adjustLike(Climate.Sampler world);
}
