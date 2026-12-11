package com.dafifi.betterworldgen.platform;

import java.nio.file.Path;

/**
 * What the mod needs from its mod loader. Each loader's entry point (in {@code src/loader/<loader>}) installs its
 * implementation before anything else runs, so the shared code never imports a loader's classes.
 */
public abstract class Platform {
    private static Platform current;

    public static Platform get() {
        if (current == null) throw new IllegalStateException("The mod loader's entry point has not run yet");
        return current;
    }

    public static void install(Platform platform) {
        current = platform;
    }

    /** The game's {@code config/} folder. */
    public abstract Path configDir();

    public abstract boolean isModLoaded(String modId);

    public abstract boolean isDedicatedServer();

    /** Runs {@code action} at the end of every client tick. Only called on clients. */
    public abstract void onClientTick(Runnable action);
}
