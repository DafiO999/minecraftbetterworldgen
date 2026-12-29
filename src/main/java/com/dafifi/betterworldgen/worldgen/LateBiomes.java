package com.dafifi.betterworldgen.worldgen;

import com.dafifi.betterworldgen.BetterWorldGeneration;
import com.dafifi.betterworldgen.compat.Compat;
import com.dafifi.betterworldgen.mixin.MultiNoiseBiomeSourceAccessor;
import com.dafifi.betterworldgen.platform.Platform;
import com.google.gson.JsonElement;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.Lifecycle;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;

/**
 * Biomes that TerraBlender and Lithostitched add for other mods only when a server starts. Before that, as in the
 * Create World screen, the generator still has its original biomes, so the preview would not show the added ones.
 *
 * <p>This repeats what the two libraries do at server start, in the same order, on copies: the player may create a world
 * from the original generator and registries, and that world must not notice that there was a preview. The one thing
 * that can't be copied is the seed Lithostitched keeps in shared objects. It sets the seed again when a server starts,
 * so callers must not create a preview for another seed after that.
 *
 * <p>Both libraries are optional and called by reflection. If a version of theirs doesn't fit, the preview shows the
 * generator's original biomes.
 */
final class LateBiomes {
    private static final String TERRABLENDER = "terrablender";
    private static final String LITHOSTITCHED = "lithostitched";
    private static final String INJECTORS = "dev.worldgen.lithostitched.impl.worldgen.biomeinjector.internal.";

    private static boolean warned;

    private LateBiomes() {}

    /** The generator's biome source as it will be once a server with this seed has started. */
    static BiomeSource withLateBiomes(NoiseBasedChunkGenerator generator, RegistryAccess registries, long seed) {
        BiomeSource original = generator.getBiomeSource();
        boolean terraBlender = Platform.get().isModLoaded(TERRABLENDER);
        boolean lithostitched = Platform.get().isModLoaded(LITHOSTITCHED);
        if (!terraBlender && !lithostitched) return original;
        try {
            BiomeSource source = lithostitched ? withoutInjectors(original) : original;
            if (!(source instanceof MultiNoiseBiomeSource)) return original;
            MultiNoiseBiomeSource copy = MultiNoiseBiomeSource.createFromList(
                new Climate.ParameterList<>(((MultiNoiseBiomeSourceAccessor) source).betterworldgen$parameters().values()));
            if (terraBlender) addTerraBlenderBiomes(copy, registries, seed);
            return lithostitched ? addLithostitchedBiomes(copy, generator, registries, seed) : copy;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            if (!warned) {
                warned = true;
                BetterWorldGeneration.LOGGER.warn("The world preview can't show the biomes that other mods add", exception);
            }
            return original;
        }
    }

    private static void addTerraBlenderBiomes(MultiNoiseBiomeSource source, RegistryAccess registries, long seed)
        throws ReflectiveOperationException {
        Class<?> regionType = Class.forName("terrablender.api.RegionType");
        Object overworld = regionType.getField("OVERWORLD").get(null);
        Class.forName("terrablender.worldgen.IExtendedParameterList")
            .getMethod("initializeForTerraBlender", RegistryAccess.class, regionType, long.class)
            .invoke(((MultiNoiseBiomeSourceAccessor) source).betterworldgen$parameters(), registries, overworld, seed);

        // Lithostitched looks at the possible biomes of the source it extends.
        HolderLookup.RegistryLookup<Biome> lookup = ((HolderLookup.Provider) registries).lookupOrThrow(Registries.BIOME);
        List<Holder<Biome>> added = new ArrayList<>();
        Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> collect = pair -> lookup.get(pair.getSecond()).ifPresent(added::add);
        Registry<?> biomes = registry(registries, Registries.BIOME).orElseThrow();
        for (Object region : (List<?>) Class.forName("terrablender.api.Regions").getMethod("get", regionType).invoke(null, overworld)) {
            Class.forName("terrablender.api.Region").getMethod("addBiomes", Registry.class, Consumer.class).invoke(region, biomes, collect);
        }
        Class.forName("terrablender.worldgen.IExtendedBiomeSource").getMethod("appendDeferredBiomesList", List.class)
            .invoke(source, List.copyOf(added));
    }

    /** The source under Lithostitched's wrapper, which only a running world has. */
    private static BiomeSource withoutInjectors(BiomeSource source) throws ReflectiveOperationException {
        Class<?> wrapper;
        try {
            wrapper = Class.forName(INJECTORS + "InjectorBiomeSource");
        } catch (ClassNotFoundException exception) {
            return source;
        }
        return wrapper.isInstance(source) ? (BiomeSource) wrapper.getMethod("rootDelegate").invoke(source) : source;
    }

    private static BiomeSource addLithostitchedBiomes(BiomeSource source, NoiseBasedChunkGenerator original, RegistryAccess registries,
        long seed) throws ReflectiveOperationException {
        Class<?> manager;
        try {
            manager = Class.forName(INJECTORS + "BiomeInjectorManager");
        } catch (ClassNotFoundException exception) {
            return source; // Versions before 1.8 don't add biomes.
        }
        NoiseBasedChunkGenerator generator = new NoiseBasedChunkGenerator(source, original.generatorSettings());
        MappedRegistry<LevelStem> dimensions = new MappedRegistry<>(Registries.LEVEL_STEM, Lifecycle.stable());
        Compat.register(dimensions, LevelStem.OVERWORLD, new LevelStem(((HolderLookup.Provider) registries)
            .lookupOrThrow(Registries.DIMENSION_TYPE).getOrThrow(BuiltinDimensionTypes.OVERWORLD), generator));

        RegistryAccess copies = withCopiedInjectors(registries);
        Class.forName("dev.worldgen.lithostitched.impl.LithostitchedInternalHooks").getField("WORLD_SEED").setLong(null, seed);
        manager.getMethod("applyBiomeInjectors", RegistryAccess.class, Registry.class, long.class)
            .invoke(null, copies, dimensions, seed);
        bindNoiseSeed(registries, seed);
        return generator.getBiomeSource();
    }

    /** Applying an injector changes it, so the preview applies copies, read back from their own data. */
    @SuppressWarnings("unchecked")
    private static RegistryAccess withCopiedInjectors(RegistryAccess registries) throws ReflectiveOperationException {
        ResourceKey<Registry<Object>> key = lithostitchedRegistry("BIOME_INJECTOR");
        Codec<Object> codec = (Codec<Object>) Class.forName("dev.worldgen.lithostitched.api.worldgen.biomeinjector.BiomeInjector")
            .getField("CODEC").get(null);
        RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, registries);
        MappedRegistry<Object> copies = new MappedRegistry<>(key, Lifecycle.stable());
        ((HolderLookup.Provider) registries).lookupOrThrow(key).listElements().forEach(injector -> {
            JsonElement data = codec.encodeStart(ops, injector.value()).result().orElseThrow();
            Compat.register(copies, injector.key(), codec.parse(ops, data).result().orElseThrow());
        });
        copies.freeze();
        return new RegistryAccess.ImmutableRegistryAccess(registries.registries().map(entry ->
            entry.key().equals(key) ? new RegistryAccess.RegistryEntry<>(key, copies) : entry));
    }

    private static void bindNoiseSeed(RegistryAccess registries, long seed) throws ReflectiveOperationException {
        java.lang.reflect.Method bind = Class.forName("dev.worldgen.lithostitched.api.worldgen.densityfunction.fastnoise.FastNoiseConfig")
            .getMethod("bind", long.class);
        Optional<Registry<Object>> noises = registry(registries, lithostitchedRegistry("FAST_NOISE_CONFIG"));
        if (noises.isEmpty()) return;
        for (Object noise : noises.get()) bind.invoke(noise, seed);
    }

    @SuppressWarnings("unchecked")
    private static ResourceKey<Registry<Object>> lithostitchedRegistry(String name) throws ReflectiveOperationException {
        return (ResourceKey<Registry<Object>>) Class.forName("dev.worldgen.lithostitched.api.registry.LithostitchedRegistries")
            .getField(name).get(null);
    }

    @SuppressWarnings("unchecked")
    private static <T> Optional<Registry<T>> registry(RegistryAccess registries, ResourceKey<Registry<T>> key) {
        return registries.registries().filter(entry -> entry.key().equals(key)).map(entry -> (Registry<T>) entry.value()).findFirst();
    }
}
