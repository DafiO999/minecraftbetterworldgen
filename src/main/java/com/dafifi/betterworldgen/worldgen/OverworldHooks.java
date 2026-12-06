package com.dafifi.betterworldgen.worldgen;

import com.dafifi.betterworldgen.WorldgenRuntime;
import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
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
    /**
     * Vanilla's Overworld climate inputs, and the {@code overworld/noise_router/*} files that Terralith and Tectonic put
     * between the noise router and those inputs.
     */
    private static final Set<String> CLIMATE = keys("overworld/continents", "overworld_large_biomes/continents",
        "overworld/temperature", "overworld_large_biomes/temperature", "overworld/vegetation", "overworld_large_biomes/vegetation",
        "overworld/noise_router/continents", "overworld/noise_router/temperature", "overworld/noise_router/vegetation");
    /** Tectonic's own land-shape inputs, which it uses instead of vanilla's. */
    private static final String TECTONIC_CONTINENTS = densityKey("tectonic", "noise/raw_continents");
    private static final String TECTONIC_EROSION = densityKey("tectonic", "noise/continent/erosion_raw");
    private static final String TECTONIC_RIDGES = densityKey("tectonic", "noise/continent/ridges");
    /** How many functions deep a climate input may hide its Overworld reference (e.g. router -> add(0, ref) -> ref). */
    static final int CLIMATE_SEARCH_DEPTH = 4;

    private OverworldHooks() {}

    private static Set<String> keys(String... paths) {
        return Arrays.stream(paths).map(path -> densityKey("minecraft", path)).collect(Collectors.toUnmodifiableSet());
    }

    private static String densityKey(String namespace, String path) {
        return "ResourceKey[minecraft:worldgen/density_function / " + namespace + ":" + path + "]";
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

    /**
     * References to every other transformed function, Tectonic's own inputs included when it follows the layout; these
     * feed terrain and biome sampling alike.
     */
    public static DensityFunction wrapReference(Holder<DensityFunction> holder) {
        Optional<ResourceKey<DensityFunction>> key = holder.unwrapKey();
        if (key.isEmpty()) return null;
        NoiseAxisFunction.Axis axis = axisOf(key.get());
        if (axis == null || axis == NoiseAxisFunction.Axis.CONTINENTS) return null;
        if (axis == NoiseAxisFunction.Axis.TECTONIC_CONTINENTS) WorldgenRuntime.markOverworldHooksApplied();
        return NoiseAxisFunction.create(axis, holder.value());
    }

    /** Minecraft 26.3+: every reference is inlined in one place, so all axes (continentalness included) wrap there. */
    public static DensityFunction wrapCompiledReference(Holder<DensityFunction> holder) {
        Optional<ResourceKey<DensityFunction>> key = holder.unwrapKey();
        if (key.isEmpty()) return null;
        NoiseAxisFunction.Axis axis = axisOf(key.get());
        if (axis == null) return null;
        if (axis == NoiseAxisFunction.Axis.CONTINENTS || axis == NoiseAxisFunction.Axis.TECTONIC_CONTINENTS) {
            WorldgenRuntime.markOverworldHooksApplied();
        }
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
        if (key.startsWith(DENSITY_FUNCTION_KEY_PREFIX + "tectonic:") && WorldgenRuntime.active().config().tectonicFollowsLayout()) {
            if (key.equals(TECTONIC_CONTINENTS)) return NoiseAxisFunction.Axis.TECTONIC_CONTINENTS;
            if (key.equals(TECTONIC_EROSION)) return NoiseAxisFunction.Axis.TECTONIC_EROSION;
            if (key.equals(TECTONIC_RIDGES)) return NoiseAxisFunction.Axis.TECTONIC_RIDGES;
        }
        return null;
    }

    /** Whether a router uses vanilla's Overworld continentalness, i.e. whether the terrain controls apply to it. */
    public static boolean isOverworldLike(NoiseRouter router) {
        return references(router.continents(), CONTINENTS);
    }

    //#if MC >= 26.3
    //$$ /**
     //$$ * Minecraft 26.3+: whether the climate controls apply to a router's climate sampler. They apply when its
     //$$ * continentalness, temperature or vegetation leads to vanilla's Overworld (or Large Biomes) climate functions, directly
     //$$ * or through a few wrappers such as Terralith's and Tectonic's {@code add(0, ...)} files. The Nether, the End and other
     //$$ * dimensions build their climate from other noises and stay unchanged.
     //$$ */
    //$$ public static boolean hasOverworldClimate(NoiseRouter router) {
        //$$ return reachesOverworldClimate(router.continents()) || reachesOverworldClimate(router.temperature())
            //$$ || reachesOverworldClimate(router.vegetation());
    //$$ }

    //$$ private static boolean reachesOverworldClimate(DensityFunction function) {
        //$$ // rewriteChildren visits every direct input, a reference's target included; returning each input unchanged
        //$$ // leaves the function as it is.
        //$$ return reachesOverworldClimate(function, OverworldHooks::referenceKey,
            //$$ (parent, visit) -> parent.rewriteChildren(child -> {
                //$$ visit.accept(child);
                //$$ return child;
            //$$ }), CLIMATE_SEARCH_DEPTH);
    //$$ }
    //#else
    /**
     * Whether the climate controls apply to a router's climate sampler: its continentalness, temperature or vegetation
     * names one of the Overworld's density functions, including the {@code overworld/noise_router/*} files that Terralith
     * and Tectonic put in between. The Nether, the End and other dimensions build their climate inline and stay unchanged.
     */
    public static boolean hasOverworldClimate(NoiseRouter router) {
        return isOverworldFunction(keyText(router.continents())) || isOverworldFunction(keyText(router.temperature()))
            || isOverworldFunction(keyText(router.vegetation()));
    }

    private static String keyText(DensityFunction function) {
        ResourceKey<?> key = referenceKey(function);
        return key == null ? null : key.toString();
    }
    //#endif

    private static final String DENSITY_FUNCTION_KEY_PREFIX = "ResourceKey[minecraft:worldgen/density_function / ";
    private static final String DENSITY_FUNCTION_KEY = DENSITY_FUNCTION_KEY_PREFIX + "minecraft:";

    /** Whether a density function key (in its text form) is one of vanilla's Overworld, Large Biomes or Amplified ones. */
    static boolean isOverworldFunction(String key) {
        if (key == null || !key.startsWith(DENSITY_FUNCTION_KEY)) return false;
        String path = key.substring(DENSITY_FUNCTION_KEY.length());
        return path.startsWith("overworld/") || path.startsWith("overworld_large_biomes/") || path.startsWith("overworld_amplified/");
    }

    /**
     * Whether {@code node}, or a function at most {@code depth} levels below it, is a reference to one of the Overworld
     * climate functions. {@code keyOf} gives a node's registry key ({@code null} for inline functions) and
     * {@code children} lists its direct inputs.
     */
    static <T> boolean reachesOverworldClimate(T node, Function<T, ResourceKey<?>> keyOf, BiConsumer<T, Consumer<T>> children,
        int depth) {
        if (matches(keyOf.apply(node), CLIMATE)) return true;
        if (depth <= 0) return false;
        boolean[] found = {false};
        children.accept(node, child -> {
            if (!found[0]) found[0] = reachesOverworldClimate(child, keyOf, children, depth - 1);
        });
        return found[0];
    }

    private static ResourceKey<?> referenceKey(DensityFunction function) {
        return function instanceof DensityFunctions.HolderHolder holder ? holder.function().unwrapKey().orElse(null) : null;
    }

    private static boolean references(DensityFunction function, Set<String> keys) {
        return matches(referenceKey(function), keys);
    }

    private static boolean matches(ResourceKey<?> key, Set<String> keys) {
        return key != null && keys.contains(key.toString());
    }
}
