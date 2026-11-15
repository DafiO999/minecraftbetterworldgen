package com.dafifi.betterworldgen.compat;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
//#if MC >= 26.3
//$$ import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
//#endif
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;

/**
 * Small wrappers around Minecraft and NeoForge APIs that changed between the supported versions. Keeping the version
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
     * NeoForge replaced the {@code FMLEnvironment.dist} field with {@code getDist()} for 1.21.10. Looking it up at runtime
     * keeps one compiled jar working on both.
     */
    public static boolean isDedicatedServer() {
        try {
            Object dist;
            try {
                dist = FMLEnvironment.class.getMethod("getDist").invoke(null);
            } catch (NoSuchMethodException exception) {
                dist = FMLEnvironment.class.getField("dist").get(null);
            }
            return dist == Dist.DEDICATED_SERVER;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Cannot determine the game environment", exception);
        }
    }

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
        return biome.getRegisteredName();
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
        //#if MC >= 26.3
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

    public static long seed(MinecraftServer server) {
        //#if MC >= 26.1
        //$$ return server.getWorldGenSettings().options().seed();
        //#else
        return server.getWorldData().worldGenOptions().seed();
        //#endif
    }
}
