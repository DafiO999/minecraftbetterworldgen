package com.dafifi.betterworldgen;

public final class WorldgenRuntime {
    public record State(GenerationConfig config, long seed) {
        public static final State VANILLA = new State(GenerationConfig.VANILLA, 0L);
    }

    private static final ThreadLocal<GenerationConfig> PENDING_NEW_WORLD = new ThreadLocal<>();
    private static volatile State active = State.VANILLA;

    private WorldgenRuntime() {}

    public static void prepareNewWorld(GenerationConfig config) {
        PENDING_NEW_WORLD.set(config);
    }

    public static GenerationConfig consumePendingNewWorld() {
        GenerationConfig config = PENDING_NEW_WORLD.get();
        PENDING_NEW_WORLD.remove();
        return config == null ? GenerationConfig.VANILLA : config;
    }

    public static void activate(GenerationConfig config, long seed) {
        active = new State(config, seed);
    }

    public static void deactivate() {
        active = State.VANILLA;
    }

    public static State active() {
        return active;
    }
}
