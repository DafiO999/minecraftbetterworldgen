package com.dafifi.betterworldgen;

import com.mojang.logging.LogUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

@Mod(BetterWorldGeneration.MOD_ID)
public final class BetterWorldGeneration {
    public static final String MOD_ID = "betterworldgen";
    public static final Logger LOGGER = LogUtils.getLogger();

    public BetterWorldGeneration() {
        MinecraftForge.EVENT_BUS.addListener(this::onServerAboutToStart);
        MinecraftForge.EVENT_BUS.addListener(this::onServerStopped);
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
