package com.dafifi.betterworldgen.client;

import com.dafifi.betterworldgen.BetterWorldGeneration;
import com.dafifi.betterworldgen.GenerationConfig;
import com.dafifi.betterworldgen.WorldgenRuntime;
import com.dafifi.betterworldgen.compat.Compat;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.gui.screens.worldselection.WorldCreationContext;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;

/**
 * Renders a small map of the real world the current seed and settings would generate: biomes from the actual biome
 * source and heights from the actual noise router, computed on background threads.
 */
final class WorldPreview {
    static final int SIZE = 72;
    static final int[] SCALES = {16, 32, 64, 128, 256};

    private static final AtomicInteger THREAD_IDS = new AtomicInteger();
    private static final int THREADS = Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors() - 2));
    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(THREADS, runnable -> {
        Thread thread = new Thread(runnable, "BetterWorldGen Preview " + THREAD_IDS.incrementAndGet());
        thread.setDaemon(true);
        thread.setPriority(Thread.MIN_PRIORITY);
        return thread;
    });
    private static final long DEBOUNCE_NANOS = 200_000_000L;

    private final AtomicInteger generation = new AtomicInteger();
    private volatile int[] colors;
    private volatile int completedRows;
    private volatile boolean unavailable;
    private long requestedAt;
    private Request pending;
    private int scaleIndex = 2;

    private record Request(WorldCreationContext context, long seed, GenerationConfig config, int blocksPerPixel) {}

    int blocksPerPixel() { return SCALES[this.scaleIndex]; }
    boolean canZoomIn() { return this.scaleIndex > 0; }
    boolean canZoomOut() { return this.scaleIndex < SCALES.length - 1; }
    void zoom(int direction) { this.scaleIndex = Math.max(0, Math.min(SCALES.length - 1, this.scaleIndex + direction)); }

    int[] colors() { return this.colors; }
    boolean unavailable() { return this.unavailable; }
    /** 0..1 progress of the newest request. */
    float progress() { return this.pending != null ? 0.0F : this.completedRows / (float) SIZE; }

    /** Schedules a new map; called whenever the settings change. Rapid changes are debounced. */
    void request(WorldCreationContext context, long seed, GenerationConfig config) {
        this.pending = new Request(context, seed, config.withAlgorithm(GenerationConfig.ALGORITHM_CURRENT), this.blocksPerPixel());
        this.requestedAt = System.nanoTime();
        this.generation.incrementAndGet();
    }

    /** Called every frame; starts the pending request once the settings stopped changing. */
    void tick() {
        Request request = this.pending;
        if (request == null || System.nanoTime() - this.requestedAt < DEBOUNCE_NANOS) return;
        this.pending = null;
        this.start(request, this.generation.get());
    }

    void cancel() {
        this.generation.incrementAndGet();
        this.pending = null;
    }

    private void start(Request request, int id) {
        ChunkGenerator generator = request.context().selectedDimensions().overworld();
        if (!(generator instanceof NoiseBasedChunkGenerator noiseGenerator)) {
            this.unavailable = true;
            return;
        }
        this.unavailable = false;
        this.completedRows = 0;
        NoiseGeneratorSettings settings = noiseGenerator.generatorSettings().value();
        LevelHeightAccessor heightAccessor = LevelHeightAccessor.create(settings.noiseSettings().minY(), settings.noiseSettings().height());
        WorldgenRuntime.State state = new WorldgenRuntime.State(request.config(), request.seed());
        int[] heights = new int[SIZE * SIZE];
        int[] biomeColors = new int[SIZE * SIZE];
        AtomicInteger remainingRows = new AtomicInteger(SIZE);
        AtomicInteger nextRow = new AtomicInteger();

        EXECUTOR.execute(() -> {
            RandomState randomState;
            WorldgenRuntime.setThreadOverride(state);
            try {
                randomState = Compat.createRandomState(settings, request.context().worldgenLoadContext(), request.seed());
            } catch (RuntimeException exception) {
                BetterWorldGeneration.LOGGER.warn("Could not create the world preview", exception);
                this.unavailable = true;
                return;
            } finally {
                WorldgenRuntime.setThreadOverride(null);
            }
            Climate.Sampler climate = Compat.climateSampler(randomState);
            Runnable worker = () -> {
                WorldgenRuntime.setThreadOverride(state);
                try {
                    int row;
                    while ((row = nextRow.getAndIncrement()) < SIZE) {
                        if (this.generation.get() != id) return;
                        this.renderRow(row, request.blocksPerPixel(), noiseGenerator, noiseGenerator.getBiomeSource(),
                            heightAccessor, randomState, climate, heights, biomeColors);
                        if (remainingRows.decrementAndGet() == 0 && this.generation.get() == id) {
                            this.colors = shade(heights, biomeColors);
                        }
                        if (this.generation.get() == id) this.completedRows = SIZE - remainingRows.get();
                    }
                } catch (RuntimeException exception) {
                    BetterWorldGeneration.LOGGER.warn("World preview failed", exception);
                    this.unavailable = true;
                } finally {
                    WorldgenRuntime.setThreadOverride(null);
                }
            };
            for (int i = 1; i < THREADS; i++) EXECUTOR.execute(worker);
            worker.run();
        });
    }

    private void renderRow(int row, int blocksPerPixel, ChunkGenerator generator, BiomeSource biomeSource,
        LevelHeightAccessor heightAccessor, RandomState randomState, Climate.Sampler climate, int[] heights, int[] biomeColors) {
        int z = (row - SIZE / 2) * blocksPerPixel;
        for (int column = 0; column < SIZE; column++) {
            int x = (column - SIZE / 2) * blocksPerPixel;
            int height = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, heightAccessor, randomState);
            int surface = Math.max(height, generator.getSeaLevel());
            Holder<Biome> biome = Compat.biomeAt(biomeSource, QuartPos.fromBlock(x), QuartPos.fromBlock(surface), QuartPos.fromBlock(z),
                climate);
            heights[row * SIZE + column] = height;
            biomeColors[row * SIZE + column] = BiomeColors.of(Compat.biomeName(biome), height < generator.getSeaLevel());
        }
    }

    /** Applies height brightness and simple hill shading (light from the north-west). */
    private static int[] shade(int[] heights, int[] biomeColors) {
        int[] result = new int[SIZE * SIZE];
        for (int z = 0; z < SIZE; z++) {
            for (int x = 0; x < SIZE; x++) {
                int index = z * SIZE + x;
                int height = heights[index];
                int color = biomeColors[index];
                double brightness;
                if (height < 63) {
                    brightness = 0.55 + 0.45 * Math.max(0.0, Math.min(1.0, (height + 10.0) / 73.0));
                } else {
                    int west = heights[z * SIZE + Math.max(0, x - 1)];
                    int north = heights[Math.max(0, z - 1) * SIZE + x];
                    double slope = ((height - west) + (height - north)) * 0.035;
                    brightness = 0.85 + Math.min(0.25, (height - 63) / 400.0) + Math.max(-0.3, Math.min(0.3, slope));
                }
                result[index] = scale(color, brightness);
            }
        }
        return result;
    }

    private static int scale(int color, double brightness) {
        int r = (int) Math.min(255, ((color >> 16) & 0xFF) * brightness);
        int g = (int) Math.min(255, ((color >> 8) & 0xFF) * brightness);
        int b = (int) Math.min(255, (color & 0xFF) * brightness);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }
}
