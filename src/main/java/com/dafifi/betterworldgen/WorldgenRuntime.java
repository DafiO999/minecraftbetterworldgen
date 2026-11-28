package com.dafifi.betterworldgen;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Holds the settings of the world that is currently running.
 *
 * <p>Density function wrappers capture the state once when they are created (when the server builds its noise router,
 * or when a preview builds its own), so the per-block hot path never reads shared state. Biome lookups read
 * {@link #active()}, which a preview thread can override for itself.
 */
public final class WorldgenRuntime {
    public record State(GenerationConfig config, long seed) {
        public static final State VANILLA = new State(GenerationConfig.VANILLA, 0L);
    }

    private static final ThreadLocal<GenerationConfig> PENDING_NEW_WORLD = new ThreadLocal<>();
    private static final ThreadLocal<State> THREAD_OVERRIDE = new ThreadLocal<>();
    private static final AtomicBoolean OVERWORLD_HOOKS_APPLIED = new AtomicBoolean();
    private static volatile State active = State.VANILLA;

    private WorldgenRuntime() {}

    public static void prepareNewWorld(GenerationConfig config) {
        PENDING_NEW_WORLD.set(config);
    }

    /** The settings chosen for a world that is being created right now, or {@code null} when none were chosen. */
    public static GenerationConfig consumePendingNewWorld() {
        GenerationConfig config = PENDING_NEW_WORLD.get();
        PENDING_NEW_WORLD.remove();
        return config;
    }

    public static void activate(GenerationConfig config, long seed) {
        active = new State(config, seed);
        OVERWORLD_HOOKS_APPLIED.set(false);
    }

    public static void deactivate() {
        active = State.VANILLA;
    }

    public static State active() {
        State override = THREAD_OVERRIDE.get();
        return override != null ? override : active;
    }

    /** The calling thread's own settings, or {@code null} when it uses the running world's. */
    public static State threadOverride() {
        return THREAD_OVERRIDE.get();
    }

    /** Makes the calling thread (e.g. a preview worker) generate with its own settings. Pass null to clear. */
    public static void setThreadOverride(State state) {
        if (state == null) THREAD_OVERRIDE.remove();
        else THREAD_OVERRIDE.set(state);
    }

    public static void markOverworldHooksApplied() {
        OVERWORLD_HOOKS_APPLIED.set(true);
    }

    /** Whether the running world's noise router contained the vanilla Overworld functions this mod hooks into. */
    public static boolean overworldHooksApplied() {
        return OVERWORLD_HOOKS_APPLIED.get();
    }
}
