package com.dafifi.betterworldgen.worldgen;

import com.dafifi.betterworldgen.WorldgenRuntime;
import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
//#if MC >= 26.3
//$$ import net.minecraft.world.level.levelgen.NoiseRouter;
//$$ import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
//$$ import net.minecraft.world.level.levelgen.densityfunction.DensityFunctions;
//#else
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseRouter;
//#endif

/**
 * Finds vanilla's named Overworld density functions by registry key. Keys are only visible while a world's noise router
 * is first wired (or, on 26.3+, compiled), which is exactly when the wrappers are inserted.
 */
public final class OverworldHooks {
    // Keys are matched by their text form, which is identical in every supported version, so the same compiled class
    // works whether the key's location class is called ResourceLocation (before 1.21.11) or Identifier.
    private static final Set<String> CONTINENTS = keys("overworld/continents", "overworld_large_biomes/continents");
    private static final Set<String> EROSION = keys("overworld/erosion", "overworld_large_biomes/erosion");
    private static final Set<String> RIDGES = keys("overworld/ridges");
    private static final Set<String> BASE_3D = keys("overworld/base_3d_noise");
    private static final Set<String> OFFSET = keys("overworld/offset", "overworld_large_biomes/offset", "overworld_amplified/offset");
    private static final Set<String> JAGGEDNESS = keys("overworld/jaggedness", "overworld_large_biomes/jaggedness",
        "overworld_amplified/jaggedness");

    private OverworldHooks() {}

    private static Set<String> keys(String... paths) {
        return Arrays.stream(paths).map(path -> "ResourceKey[minecraft:worldgen/density_function / minecraft:" + path + "]")
            .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * Inputs of vanilla's terrain shape splines. Continentalness is only transformed here (not where the climate sampler
     * reads it), because before 26.3 biome lookups apply the land-shape changes themselves.
     */
    public static DensityFunction wrapSplineCoordinate(Holder<DensityFunction> holder) {
        Optional<ResourceKey<DensityFunction>> key = holder.unwrapKey();
        if (key.isEmpty()) return null;
        if (CONTINENTS.contains(key.get().toString())) {
            WorldgenRuntime.markOverworldHooksApplied();
            return NoiseAxisFunction.create(NoiseAxisFunction.Axis.CONTINENTS, holder.value());
        }
        return wrapReference(holder);
    }

    /** References to every other transformed function; these feed terrain and biome sampling alike. */
    public static DensityFunction wrapReference(Holder<DensityFunction> holder) {
        Optional<ResourceKey<DensityFunction>> key = holder.unwrapKey();
        if (key.isEmpty()) return null;
        NoiseAxisFunction.Axis axis = axisOf(key.get());
        return axis == null || axis == NoiseAxisFunction.Axis.CONTINENTS ? null : NoiseAxisFunction.create(axis, holder.value());
    }

    /** Minecraft 26.3+: every reference is inlined in one place, so all axes (continentalness included) wrap there. */
    public static DensityFunction wrapCompiledReference(Holder<DensityFunction> holder) {
        Optional<ResourceKey<DensityFunction>> key = holder.unwrapKey();
        if (key.isEmpty()) return null;
        NoiseAxisFunction.Axis axis = axisOf(key.get());
        if (axis == null) return null;
        if (axis == NoiseAxisFunction.Axis.CONTINENTS) WorldgenRuntime.markOverworldHooksApplied();
        return NoiseAxisFunction.create(axis, holder.value());
    }

    private static NoiseAxisFunction.Axis axisOf(ResourceKey<DensityFunction> resourceKey) {
        String key = resourceKey.toString();
        if (CONTINENTS.contains(key)) return NoiseAxisFunction.Axis.CONTINENTS;
        if (EROSION.contains(key)) return NoiseAxisFunction.Axis.EROSION;
        if (RIDGES.contains(key)) return NoiseAxisFunction.Axis.RIDGES;
        if (BASE_3D.contains(key)) return NoiseAxisFunction.Axis.BASE_3D;
        if (OFFSET.contains(key)) return NoiseAxisFunction.Axis.OFFSET;
        if (JAGGEDNESS.contains(key)) return NoiseAxisFunction.Axis.JAGGEDNESS;
        return null;
    }

    /** Whether a router uses vanilla's Overworld continentalness, i.e. whether the terrain controls apply to it. */
    public static boolean isOverworldLike(NoiseRouter router) {
        return router.continents() instanceof DensityFunctions.HolderHolder holder
            && holder.function().unwrapKey().filter(key -> CONTINENTS.contains(key.toString())).isPresent();
    }
}
