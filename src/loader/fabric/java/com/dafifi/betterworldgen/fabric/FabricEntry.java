package com.dafifi.betterworldgen.fabric;

import com.dafifi.betterworldgen.BetterWorldGeneration;
import com.dafifi.betterworldgen.platform.Platform;
import java.nio.file.Path;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;

public final class FabricEntry extends Platform implements ModInitializer {
    @Override
    public void onInitialize() {
        BetterWorldGeneration.init(this);
        ServerLifecycleEvents.SERVER_STARTING.register(BetterWorldGeneration::onServerAboutToStart);
        ServerLifecycleEvents.SERVER_STARTED.register(BetterWorldGeneration::onServerStarted);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> BetterWorldGeneration.onServerStopped());
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> BetterWorldGeneration.registerCommands(dispatcher));
    }

    @Override
    public Path configDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    @Override
    public boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    @Override
    public boolean isDedicatedServer() {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.SERVER;
    }

    @Override
    public void onClientTick(Runnable action) {
        FabricClientTicks.register(action);
    }
}
