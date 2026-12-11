package com.dafifi.betterworldgen.forge;

import com.dafifi.betterworldgen.BetterWorldGeneration;
import com.dafifi.betterworldgen.platform.Platform;
import java.nio.file.Path;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
//#if MC < 26.1
import net.minecraftforge.common.MinecraftForge;
//#endif

@Mod(BetterWorldGeneration.MOD_ID)
public final class ForgeEntry extends Platform {
    public ForgeEntry() {
        BetterWorldGeneration.init(this);
        //#if MC >= 26.1
        //$$ ServerAboutToStartEvent.BUS.addListener(event -> BetterWorldGeneration.onServerAboutToStart(event.getServer()));
        //$$ ServerStartedEvent.BUS.addListener(event -> BetterWorldGeneration.onServerStarted(event.getServer()));
        //$$ ServerStoppedEvent.BUS.addListener(event -> BetterWorldGeneration.onServerStopped());
        //$$ RegisterCommandsEvent.BUS.addListener(event -> BetterWorldGeneration.registerCommands(event.getDispatcher()));
        //#else
        MinecraftForge.EVENT_BUS.addListener((ServerAboutToStartEvent event) -> BetterWorldGeneration.onServerAboutToStart(event.getServer()));
        MinecraftForge.EVENT_BUS.addListener((ServerStartedEvent event) -> BetterWorldGeneration.onServerStarted(event.getServer()));
        MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> BetterWorldGeneration.onServerStopped());
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> BetterWorldGeneration.registerCommands(event.getDispatcher()));
        //#endif
    }

    @Override
    public Path configDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    @Override
    public boolean isModLoaded(String modId) {
        //#if MC >= 26.1
        //$$ return ModList.isLoaded(modId);
        //#else
        return ModList.get().isLoaded(modId);
        //#endif
    }

    @Override
    public boolean isDedicatedServer() {
        return FMLEnvironment.dist == Dist.DEDICATED_SERVER;
    }

    @Override
    public void onClientTick(Runnable action) {
        //#if MC >= 26.1
        //$$ TickEvent.ClientTickEvent.Post.BUS.addListener(event -> action.run());
        //#else
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) action.run();
        });
        //#endif
    }
}
