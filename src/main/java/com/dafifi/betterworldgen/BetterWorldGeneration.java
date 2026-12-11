package com.dafifi.betterworldgen;

import com.dafifi.betterworldgen.compat.Compat;
import com.mojang.logging.LogUtils;
import net.minecraft.server.MinecraftServer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.slf4j.Logger;

@Mod(BetterWorldGeneration.MOD_ID)
public final class BetterWorldGeneration {
    public static final String MOD_ID = "betterworldgen";
    public static final Logger LOGGER = LogUtils.getLogger();

    public BetterWorldGeneration() {
        WorldgenSetting.setLoadedMods(ModList.get()::isLoaded);
        NeoForge.EVENT_BUS.addListener(this::onServerAboutToStart);
        NeoForge.EVENT_BUS.addListener(this::onServerStarted);
        NeoForge.EVENT_BUS.addListener(this::onServerStopped);
        NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);
        if (Boolean.getBoolean("betterworldgen.selftest") && !Compat.isDedicatedServer()) {
            com.dafifi.betterworldgen.client.ClientSelfTest.register();
        }
        if (System.getProperty("betterworldgen.showcase", "").length() > 0 && !Compat.isDedicatedServer()) {
            com.dafifi.betterworldgen.client.ClientShowcase.register();
        }
    }

    private void onServerAboutToStart(ServerAboutToStartEvent event) {
        GenerationConfig config = configOf(event.getServer());
        WorldgenRuntime.activate(config, Compat.seed(event.getServer()));
        LOGGER.info("Better World Generation settings for this world: {}", config.summary());
        if (config.isLegacy() && !config.isVanilla() && !Compat.LEGACY_ALGORITHM_SUPPORTED) {
            LOGGER.warn("This world was created with Better World Generation 1.0.x. This Minecraft version rewrote the noise "
                + "system that version relied on, so new chunks use the current algorithm and may not line up with older terrain.");
        }
    }

    private void onServerStarted(ServerStartedEvent event) {
        GenerationConfig config = WorldgenRuntime.active().config();
        if (!config.isVanilla() && !WorldgenRuntime.overworldHooksApplied()) {
            LOGGER.warn("The Overworld does not use vanilla's continentalness noise (another world generation mod probably "
                + "replaces it). Better World Generation's land, terrain and climate controls may have little or no effect.");
        }
        if (Boolean.getBoolean("betterworldgen.selftest")) SelfTest.runOnServer(event.getServer());
    }

    private void onServerStopped(ServerStoppedEvent event) {
        WorldgenRuntime.deactivate();
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        WorldgenCommand.register(event.getDispatcher());
    }

    public static GenerationConfig configOf(MinecraftServer server) {
        return server.getWorldData() instanceof WorldgenConfigHolder holder ? holder.betterworldgen$getConfig() : GenerationConfig.VANILLA;
    }
}
