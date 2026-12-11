package com.dafifi.betterworldgen.worldgen;

import com.dafifi.betterworldgen.WorldgenRuntime;

/** Added to {@code Climate.Sampler} by a mixin before Minecraft 26.3. */
public interface ClimateSamplerExtension {
    /**
     * Makes this sampler report the climate adjusted for {@code state}'s biome controls. {@code landShape} says whether
     * its continentalness is vanilla's raw noise, to which the land-shape controls still have to be applied.
     */
    void betterworldgen$adjust(WorldgenRuntime.State state, boolean landShape);
}
