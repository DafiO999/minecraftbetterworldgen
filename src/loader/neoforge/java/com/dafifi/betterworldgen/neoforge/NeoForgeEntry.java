package com.dafifi.betterworldgen.neoforge;

import com.dafifi.betterworldgen.BetterWorldGeneration;
import com.dafifi.betterworldgen.platform.Platform;
import java.nio.file.Path;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

@Mod(BetterWorldGeneration.MOD_ID)
public final class NeoForgeEntry extends Platform {
    public NeoForgeEntry() {
        BetterWorldGeneration.init(this);
        NeoForge.EVENT_BUS.addListener((ServerAboutToStartEvent event) -> BetterWorldGeneration.onServerAboutToStart(event.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) -> BetterWorldGeneration.onServerStarted(event.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> BetterWorldGeneration.onServerStopped());
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> BetterWorldGeneration.registerCommands(event.getDispatcher()));
    }

    @Override
    public Path configDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    @Override
    public boolean isModLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }

    @Override
    public boolean isDedicatedServer() {
        //#if MC >= 26.1
        //$$ return FMLEnvironment.getDist() == Dist.DEDICATED_SERVER;
        //#else
        return FMLEnvironment.dist == Dist.DEDICATED_SERVER;
        //#endif
    }

    @Override
    public void onClientTick(Runnable action) {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> action.run());
    }
}
