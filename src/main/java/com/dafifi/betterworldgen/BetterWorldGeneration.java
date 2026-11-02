package com.dafifi.betterworldgen;

import com.mojang.logging.LogUtils;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.slf4j.Logger;

@Mod(BetterWorldGeneration.MOD_ID)
public final class BetterWorldGeneration {
    public static final String MOD_ID = "betterworldgen";
    public static final Logger LOGGER = LogUtils.getLogger();

    public BetterWorldGeneration() {
        NeoForge.EVENT_BUS.addListener(this::onServerAboutToStart);
        NeoForge.EVENT_BUS.addListener(this::onServerStopped);
        LOGGER.info("Better World Generation initialized");
    }

    private void onServerAboutToStart(ServerAboutToStartEvent event) {
        GenerationConfig config = GenerationConfig.VANILLA;
        if (event.getServer().getWorldData() instanceof WorldgenConfigHolder holder) {
            config = holder.betterworldgen$getConfig();
        }
        WorldgenRuntime.activate(config, event.getServer().getWorldData().worldGenOptions().seed());
        LOGGER.info("Activated per-world generation settings: {}", config.isVanilla() ? "Vanilla" : config.summary());
    }

    private void onServerStopped(ServerStoppedEvent event) {
        WorldgenRuntime.deactivate();
    }
}
