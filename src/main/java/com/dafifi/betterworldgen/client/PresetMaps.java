package com.dafifi.betterworldgen.client;

import com.dafifi.betterworldgen.BetterWorldGeneration;
import com.dafifi.betterworldgen.GenerationConfig;
import com.dafifi.betterworldgen.worldgen.PreviewSampler;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.gui.screens.worldselection.WorldCreationContext;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;

/**
 * Small maps of what each preset makes of the seed the player has, for the preset cards. They are computed in the
 * background, in the order the cards first ask for them, so the ones on screen come first. Each is drawn roughly at
 * once and in full after the others have their rough one.
 */
final class PresetMaps {
    /** Places that are looked at along each side. */
    private static final int SIZE = 24;
    static final int PIXELS = SIZE * MapPainter.SCALE;
    /** Places across that share one sample in the rough map. */
    private static final int ROUGH = 4;

    private static final AtomicInteger THREAD_IDS = new AtomicInteger();
    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(2, runnable -> {
        Thread thread = new Thread(runnable, "BetterWorldGen Preset Maps " + THREAD_IDS.incrementAndGet());
        thread.setDaemon(true);
        thread.setPriority(Thread.MIN_PRIORITY);
        return thread;
    });

    private final AtomicInteger generation = new AtomicInteger();
    private final Map<GenerationConfig, int[]> maps = new ConcurrentHashMap<>();
    /** Asked for and not finished; only used on the render thread. */
    private final Set<GenerationConfig> requested = new HashSet<>();
    /** Configs whose full map is finished. */
    private final Set<GenerationConfig> finished = ConcurrentHashMap.newKeySet();
    private ChunkGenerator generator;
    private long seed;
    private WorldCreationContext context;

    /** Sets the world the maps are of; maps of another one are dropped. */
    void use(WorldCreationContext context, long seed) {
        ChunkGenerator generator = context.selectedDimensions().overworld();
        if (this.context != null && this.generator == generator && this.seed == seed
            && this.context.worldgenLoadContext() == context.worldgenLoadContext()) return;
        this.generation.incrementAndGet();
        this.maps.clear();
        this.finished.clear();
        this.requested.clear();
        this.generator = generator;
        this.context = context;
        this.seed = seed;
    }

    /** The map so far as ARGB pixels, a new array only when it got better, or null before that. Call on the render thread. */
    int[] get(GenerationConfig config) {
        if (!this.finished.contains(config) && this.generator instanceof NoiseBasedChunkGenerator && this.requested.add(config)) this.start(config);
        return this.maps.get(config);
    }

    /** Whether every map that was asked for is finished; used by the client self-test. */
    boolean complete() {
        return this.finished.containsAll(this.requested);
    }

    /** Stops making maps. Like {@link WorldPreview#cancel()} it waits for a sampler that is being created. */
    void cancel() {
        this.generation.incrementAndGet();
        synchronized (WorldPreview.SAMPLER_LOCK) {
            this.requested.clear();
        }
    }

    private void start(GenerationConfig config) {
        int id = this.generation.get();
        ChunkGenerator generator = this.generator;
        WorldCreationContext context = this.context;
        long seed = this.seed;
        this.run(() -> {
            PreviewSampler sampler;
            synchronized (WorldPreview.SAMPLER_LOCK) {
                if (this.generation.get() != id) return;
                sampler = PreviewSampler.create(generator, context.worldgenLoadContext(), config, seed);
            }
            this.draw(sampler, config, ROUGH, id);
            this.run(() -> {
                if (this.draw(sampler, config, 1, id)) this.finished.add(config);
            });
        });
    }

    private void run(Runnable work) {
        EXECUTOR.execute(() -> {
            try {
                work.run();
            } catch (RuntimeException exception) {
                // The card keeps the picture it has; the preset itself still works.
                BetterWorldGeneration.LOGGER.warn("Could not draw the map of a preset", exception);
            }
        });
    }

    /** Draws the map with one sample for every {@code step}×{@code step} places; false if it is no longer wanted. */
    private boolean draw(PreviewSampler sampler, GenerationConfig config, int step, int id) {
        int samples = SIZE / step;
        int[] heights = new int[samples * samples];
        int[] colors = new int[samples * samples];
        double blocksPerSample = WorldPreview.span(config) / samples;
        for (int i = 0; i < heights.length; i++) {
            if (this.generation.get() != id) return false;
            int x = (int) Math.round((i % samples + 0.5 - samples / 2.0) * blocksPerSample);
            int z = (int) Math.round((i / samples + 0.5 - samples / 2.0) * blocksPerSample);
            PreviewSampler.Column column = sampler.column(x, z);
            heights[i] = column.height();
            colors[i] = BiomeColors.of(column.biome(), column.temperature(), column.height() < sampler.seaLevel());
        }
        int[] map = MapPainter.paint(MapPainter.withoutSpecks(colors, heights, samples), heights, null, samples, step * MapPainter.SCALE, blocksPerSample);
        if (this.generation.get() != id) return false;
        this.maps.put(config, map);
        return true;
    }
}
