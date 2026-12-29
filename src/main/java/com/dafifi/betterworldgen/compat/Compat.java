package com.dafifi.betterworldgen.compat;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.QuartPos;
import net.minecraft.core.WritableRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
//#if MC >= 26.3
//$$ import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
//#endif

/**
 * Small wrappers around Minecraft APIs that changed between the supported versions. Keeping the version
 * switches here keeps the rest of the code free of preprocessor blocks.
 */
public final class Compat {
    /** Whether this Minecraft version can still run algorithm 1 (mod 1.0.x worlds) exactly as it was. */
    //#if MC >= 26.3
    //$$ public static final boolean LEGACY_ALGORITHM_SUPPORTED = false;
    //#else
    public static final boolean LEGACY_ALGORITHM_SUPPORTED = true;
    //#endif

    private Compat() {}

    /**
     * Text that copies {@code value} to the clipboard when clicked in chat. Click events became records in 1.21.5; they
     * are created reflectively so one compiled jar supports both forms (NeoForge runs with Mojang's names).
     */
    public static MutableComponent copyableText(String value) {
        MutableComponent text = Component.literal(value).withStyle(ChatFormatting.GREEN, ChatFormatting.UNDERLINE);
        try {
            Object click;
            try {
                click = Class.forName("net.minecraft.network.chat.ClickEvent$CopyToClipboard").getConstructor(String.class).newInstance(value);
            } catch (ClassNotFoundException exception) {
                Class<?> action = Class.forName("net.minecraft.network.chat.ClickEvent$Action");
                Object copy = action.getField("COPY_TO_CLIPBOARD").get(null);
                click = ClickEvent.class.getConstructor(action, String.class).newInstance(copy, value);
            }
            ClickEvent event = (ClickEvent) click;
            return text.withStyle(style -> style.withClickEvent(event));
        } catch (ReflectiveOperationException | RuntimeException exception) {
            return text;
        }
    }

    public static String biomeName(Holder<Biome> biome) {
        //#if MC >= 1.20.5
        return biome.getRegisteredName();
        //#else
        //$$ return biome.unwrapKey().map(key -> key.location().toString()).orElse("[unregistered]");
        //#endif
    }

    /** The world spawn; {@code getSharedSpawnPos()} became {@code getRespawnData().pos()} in 1.21.10. Self-test only. */
    public static BlockPos spawnPos(ServerLevel level) {
        try {
            try {
                Object data = level.getClass().getMethod("getRespawnData").invoke(level);
                return (BlockPos) data.getClass().getMethod("pos").invoke(data);
            } catch (NoSuchMethodException exception) {
                return (BlockPos) level.getClass().getMethod("getSharedSpawnPos").invoke(level);
            }
        } catch (ReflectiveOperationException exception) {
            return BlockPos.ZERO;
        }
    }

    public static RandomState createRandomState(NoiseGeneratorSettings settings, net.minecraft.core.RegistryAccess registries, long seed) {
        //#if MC >= 26.4
        //$$ return RandomState.createForTesting(registries.lookupOrThrow(Registries.NOISE), seed, settings);
        //#elif MC >= 26.3
        //$$ return RandomState.create(registries.lookupOrThrow(Registries.NOISE), seed, settings);
        //#else
        // Through HolderLookup.Provider: RegistryAccess narrowed this method's return type in 1.21.2.
        return RandomState.create(settings, ((HolderLookup.Provider) registries).lookupOrThrow(Registries.NOISE), seed);
        //#endif
    }

    public static Climate.Sampler climateSampler(RandomState randomState) {
        //#if MC >= 26.3
        //$$ return randomState.createClimateSampler(SamplerContext.EMPTY_UNCACHED);
        //#else
        return randomState.sampler();
        //#endif
    }

    /** The biome a biome source places at a quart position. */
    public static Holder<Biome> biomeAt(BiomeSource source, int quartX, int quartY, int quartZ, Climate.Sampler sampler) {
        //#if MC >= 26.3
        //$$ return source.createResolver(sampler).getNoiseBiome(quartX, quartY, quartZ);
        //#else
        return source.getNoiseBiome(quartX, quartY, quartZ, sampler);
        //#endif
    }

    /** The biome stored in a generated chunk at a quart position. */
    public static Holder<Biome> storedBiome(ChunkAccess chunk, int quartX, int quartY, int quartZ) {
        //#if MC >= 26.4
        //$$ return chunk.getBiome(QuartPos.toBlock(quartX), QuartPos.toBlock(quartY), QuartPos.toBlock(quartZ));
        //#else
        return chunk.getNoiseBiome(quartX, quartY, quartZ);
        //#endif
    }

    /** Adds an entry to a registry under construction. */
    public static <T> void register(WritableRegistry<T> registry, ResourceKey<T> key, T value) {
        //#if MC >= 1.20.5
        registry.register(key, value, net.minecraft.core.RegistrationInfo.BUILT_IN);
        //#else
        //$$ registry.register(key, value, com.mojang.serialization.Lifecycle.stable());
        //#endif
    }

    public static long seed(MinecraftServer server) {
        //#if MC >= 26.1
        //$$ return server.getWorldGenSettings().options().seed();
        //#else
        return server.getWorldData().worldGenOptions().seed();
        //#endif
    }
}
