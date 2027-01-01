package com.dafifi.betterworldgen;

import com.dafifi.betterworldgen.compat.Compat;
import com.dafifi.betterworldgen.platform.Platform;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.logging.LogUtils;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;

/**
 * The mod's life cycle, independent of the mod loader. Each loader's entry point calls {@link #init} first and then
 * forwards the server and command events below.
 */
public final class BetterWorldGeneration {
    public static final String MOD_ID = "betterworldgen";
    public static final Logger LOGGER = LogUtils.getLogger();

    private BetterWorldGeneration() {}

    public static void init(Platform platform) {
        Platform.install(platform);
        WorldgenSetting.setLoadedMods(platform::isModLoaded);
        if (Boolean.getBoolean("betterworldgen.selftest") && !platform.isDedicatedServer()) {
            com.dafifi.betterworldgen.client.ClientSelfTest.register();
        }
        if (System.getProperty("betterworldgen.showcase", "").length() > 0 && !platform.isDedicatedServer()) {
            com.dafifi.betterworldgen.client.ClientShowcase.register();
        }
    }

    /** Before the server loads its worlds. */
    public static void onServerAboutToStart(MinecraftServer server) {
        GenerationConfig config = configOf(server);
        WorldgenRuntime.activate(config, Compat.seed(server));
        LOGGER.info("Better World Generation settings for this world: {}", config.summary());
        if (config.isLegacy() && !config.isVanilla() && !Compat.LEGACY_ALGORITHM_SUPPORTED) {
            LOGGER.warn("This world was created with Better World Generation 1.0.x. This Minecraft version rewrote the noise "
                + "system that version relied on, so new chunks use the current algorithm and may not line up with older terrain.");
        }
    }

    public static void onServerStarted(MinecraftServer server) {
        GenerationConfig config = WorldgenRuntime.active().config();
        if (!config.isVanilla() && !WorldgenRuntime.overworldHooksApplied()) {
            LOGGER.warn("The Overworld does not use vanilla's continentalness noise (another world generation mod probably "
                + "replaces it). Better World Generation's land, terrain and climate controls may have little or no effect.");
        }
        if (Boolean.getBoolean("betterworldgen.selftest") && server.isDedicatedServer()) SelfTest.runOnServer(server);
    }

    public static void onServerStopped() {
        WorldgenRuntime.deactivate();
    }

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        WorldgenCommand.register(dispatcher);
    }

    public static GenerationConfig configOf(MinecraftServer server) {
        return server.getWorldData() instanceof WorldgenConfigHolder holder ? holder.betterworldgen$getConfig() : GenerationConfig.VANILLA;
    }
}
