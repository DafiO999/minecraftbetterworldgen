package com.dafifi.betterworldgen.client;

import com.dafifi.betterworldgen.BetterWorldGeneration;
import com.dafifi.betterworldgen.GenerationConfig;
import com.dafifi.betterworldgen.worldgen.PreviewSampler;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.gui.screens.worldselection.WorldCreationContext;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;

/**
 * Renders a small map of the real world the current seed and settings would generate: biomes from the actual biome
 * source and heights from the actual noise router, computed on background threads.
 *
 * <p>The map fills in from the center outwards. It is split into COARSE×COARSE blocks taken nearest-center first: every
 * block first gets one sampled column (a rough map that spreads out quickly), then all of its columns. Each frame the
 * screen gets the map as far as it is known, with the previous map dimmed where nothing new has arrived yet.
 */
final class WorldPreview {
    static final int SIZE = 72;
    static final int[] SCALES = {16, 32, 64, 128, 256, 512, 1024};

    private static final AtomicInteger THREAD_IDS = new AtomicInteger();
    private static final int THREADS = Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors() - 2));
    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(THREADS, runnable -> {
        Thread thread = new Thread(runnable, "BetterWorldGen Preview " + THREAD_IDS.incrementAndGet());
        thread.setDaemon(true);
        thread.setPriority(Thread.MIN_PRIORITY);
        return thread;
    });
    private static final long DEBOUNCE_NANOS = 150_000_000L;
    /** Side of a block: the rough pass samples one column per block, the detailed pass all of them. */
    private static final int COARSE = 4;
    private static final int BLOCKS_PER_SIDE = SIZE / COARSE;
    private static final int BLOCKS = BLOCKS_PER_SIDE * BLOCKS_PER_SIDE;
    /** Block indices nearest the center first, each ring in angle order, so the map grows outwards smoothly. */
    private static final int[] BLOCK_ORDER = centerOutOrder();
    /** Not computed yet, roughly known (the block's one sampled column), or exactly known. */
    private static final byte UNKNOWN = 0;
    private static final byte ROUGH = 1;
    private static final byte EXACT = 2;
    private static final int BACKGROUND = 0xFF202020;
    /** Brightness of the previous map until new data replaces it, and of rough blocks so the sharp area stands out. */
    private static final double PREVIOUS_DIM = 0.55;
    private static final double ROUGH_DIM = 0.88;

    private final AtomicInteger generation = new AtomicInteger();
    private volatile Job job;
    private volatile boolean unavailable;
    /** How long the last finished map took from start to finish, for the client self-test. */
    private volatile long lastDurationNanos;
    /** How long the last map took until the rough pass covered all of it. */
    private volatile long lastCoarseNanos;
    private long requestedAt;
    private Request pending;
    private int scaleIndex = 2;
    /** The sampler of the last map, reused when only the zoom changes (building one sets up the whole noise router). */
    private SamplerKey samplerKey;
    private PreviewSampler sampler;
    // The image last handed to the screen; rebuilt on the render thread whenever a block of the job has finished.
    private Job composedJob;
    private int composedVersion = -1;
    private int[] composed;

    private record Request(WorldCreationContext context, long seed, GenerationConfig config, int blocksPerPixel) {}

    private record SamplerKey(ChunkGenerator generator, Object registries, long seed, GenerationConfig config) {
        boolean matches(SamplerKey other) {
            return other != null && this.generator == other.generator && this.registries == other.registries
                && this.seed == other.seed && this.config.equals(other.config);
        }
    }

    /**
     * One map being computed. Workers write a block's columns under the job's lock, then bump {@code version}; the
     * render thread reads {@code version} first, so it sees every block finished before that.
     */
    private static final class Job {
        final int id;
        final int blocksPerPixel;
        final int[] heights = new int[SIZE * SIZE];
        final int[] biomeColors = new int[SIZE * SIZE];
        final byte[] state = new byte[SIZE * SIZE];
        /** The map that was shown when this job started, already dimmed; null for the first map. */
        final int[] previous;
        final AtomicInteger nextTask = new AtomicInteger();
        final AtomicInteger roughLeft = new AtomicInteger(BLOCKS);
        final AtomicInteger exactLeft = new AtomicInteger(BLOCKS);
        final AtomicInteger version = new AtomicInteger();
        final long startedAt = System.nanoTime();

        Job(int id, int blocksPerPixel, int[] previous) {
            this.id = id;
            this.blocksPerPixel = blocksPerPixel;
            this.previous = previous;
        }
    }

    int blocksPerPixel() { return SCALES[this.scaleIndex]; }
    boolean canZoomIn() { return this.scaleIndex > 0; }
    boolean canZoomOut() { return this.scaleIndex < SCALES.length - 1; }
    void zoom(int direction) { this.scaleIndex = Math.max(0, Math.min(SCALES.length - 1, this.scaleIndex + direction)); }

    /** Picks the closest zoom level that shows at least {@code blocks} across. */
    void fit(double blocks) {
        this.scaleIndex = SCALES.length - 1;
        for (int i = 0; i < SCALES.length; i++) {
            if (SCALES[i] * SIZE >= blocks) {
                this.scaleIndex = i;
                break;
            }
        }
    }

    long lastDurationNanos() { return this.lastDurationNanos; }
    long lastCoarseNanos() { return this.lastCoarseNanos; }
    boolean unavailable() { return this.unavailable; }

    /** 0..1: how much of the newest map is known exactly. */
    float progress() {
        Job job = this.job;
        if (this.pending != null || job == null) return 0.0F;
        return (BLOCKS - job.exactLeft.get()) / (float) BLOCKS;
    }

    /**
     * The map as far as it is known, as ARGB pixels, or null before the first map started. A new array whenever it
     * changed, the same one otherwise. Call on the render thread.
     */
    int[] colors() {
        Job job = this.job;
        if (job == null) return null;
        int version = job.version.get();
        if (job != this.composedJob || version != this.composedVersion) {
            this.composed = compose(job);
            this.composedJob = job;
            this.composedVersion = version;
        }
        return this.composed;
    }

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

    /**
     * Stops the preview. Waits for a sampler that is being created: creating one gives other mods' shared biome data the
     * preview's seed, which must not happen any more once the player can start a world.
     */
    void cancel() {
        this.generation.incrementAndGet();
        this.pending = null;
        synchronized (this) {
            this.sampler = null;
            this.samplerKey = null;
        }
    }

    private void start(Request request, int id) {
        ChunkGenerator generator = request.context().selectedDimensions().overworld();
        if (!(generator instanceof NoiseBasedChunkGenerator)) {
            this.unavailable = true;
            return;
        }
        this.unavailable = false;
        int[] shown = this.colors();
        Job job = new Job(id, request.blocksPerPixel(), shown == null ? null : dim(shown));
        this.job = job;
        SamplerKey key = new SamplerKey(generator, request.context().worldgenLoadContext(), request.seed(), request.config());
        EXECUTOR.execute(() -> {
            if (this.generation.get() != id) return;
            PreviewSampler sampler;
            try {
                sampler = this.sampler(key, request, id);
            } catch (RuntimeException exception) {
                BetterWorldGeneration.LOGGER.warn("Could not create the world preview", exception);
                this.unavailable = true;
                return;
            }
            if (sampler == null) return;
            Runnable worker = () -> {
                try {
                    int task;
                    // Tasks 0..BLOCKS-1 are the rough pass, BLOCKS..2*BLOCKS-1 the detailed one, both center-out.
                    while ((task = job.nextTask.getAndIncrement()) < 2 * BLOCKS) {
                        if (this.generation.get() != id) return;
                        int block = BLOCK_ORDER[task % BLOCKS];
                        if (task < BLOCKS) {
                            this.roughBlock(job, block, sampler);
                            if (job.roughLeft.decrementAndGet() == 0) this.lastCoarseNanos = System.nanoTime() - job.startedAt;
                        } else {
                            this.exactBlock(job, block, sampler);
                            if (job.exactLeft.decrementAndGet() == 0 && this.generation.get() == id) {
                                this.lastDurationNanos = System.nanoTime() - job.startedAt;
                            }
                        }
                        job.version.incrementAndGet();
                    }
                } catch (RuntimeException exception) {
                    BetterWorldGeneration.LOGGER.warn("World preview failed", exception);
                    this.unavailable = true;
                }
            };
            for (int i = 1; i < THREADS; i++) EXECUTOR.execute(worker);
            worker.run();
        });
    }

    /** The sampler for a request: the previous one if only the zoom changed, otherwise a new one. Null once outdated. */
    private synchronized PreviewSampler sampler(SamplerKey key, Request request, int id) {
        if (this.generation.get() != id) return null;
        if (this.sampler != null && key.matches(this.samplerKey)) return this.sampler;
        // The same sampler the self-test compares against a real generated world.
        PreviewSampler created = PreviewSampler.create(key.generator(), request.context().worldgenLoadContext(), request.config(), request.seed());
        this.samplerKey = key;
        this.sampler = created;
        return created;
    }

    /** Samples the block's center column and spreads it over the block; that one pixel is then known exactly. */
    private void roughBlock(Job job, int block, PreviewSampler sampler) {
        int left = block % BLOCKS_PER_SIDE * COARSE;
        int top = block / BLOCKS_PER_SIDE * COARSE;
        int cx = left + COARSE / 2;
        int cz = top + COARSE / 2;
        PreviewSampler.Column sample = this.sample(sampler, cx, cz, job.blocksPerPixel);
        int color = BiomeColors.of(sample.biome(), sample.temperature(), sample.height() < sampler.seaLevel());
        synchronized (job) {
            for (int z = top; z < top + COARSE; z++) {
                for (int x = left; x < left + COARSE; x++) {
                    int index = z * SIZE + x;
                    if (job.state[index] == EXACT) continue;
                    job.heights[index] = sample.height();
                    job.biomeColors[index] = color;
                    job.state[index] = x == cx && z == cz ? EXACT : ROUGH;
                }
            }
        }
    }

    /** Samples every column of the block that is not known exactly yet. */
    private void exactBlock(Job job, int block, PreviewSampler sampler) {
        int left = block % BLOCKS_PER_SIDE * COARSE;
        int top = block / BLOCKS_PER_SIDE * COARSE;
        int[] heights = new int[COARSE * COARSE];
        int[] colors = new int[COARSE * COARSE];
        boolean[] sampled = new boolean[COARSE * COARSE];
        for (int z = 0; z < COARSE; z++) {
            for (int x = 0; x < COARSE; x++) {
                int index = (top + z) * SIZE + left + x;
                boolean known;
                synchronized (job) {
                    known = job.state[index] == EXACT;
                }
                if (known) continue;
                PreviewSampler.Column sample = this.sample(sampler, left + x, top + z, job.blocksPerPixel);
                heights[z * COARSE + x] = sample.height();
                colors[z * COARSE + x] = BiomeColors.of(sample.biome(), sample.temperature(), sample.height() < sampler.seaLevel());
                sampled[z * COARSE + x] = true;
            }
        }
        synchronized (job) {
            for (int i = 0; i < sampled.length; i++) {
                if (!sampled[i]) continue;
                int index = (top + i / COARSE) * SIZE + left + i % COARSE;
                job.heights[index] = heights[i];
                job.biomeColors[index] = colors[i];
                job.state[index] = EXACT;
            }
        }
    }

    private PreviewSampler.Column sample(PreviewSampler sampler, int pixelX, int pixelZ, int blocksPerPixel) {
        return sampler.column((pixelX - SIZE / 2) * blocksPerPixel, (pixelZ - SIZE / 2) * blocksPerPixel);
    }

    /**
     * The map as far as the job knows it: shaded heights where known (rough blocks a little darker), the dimmed previous
     * map elsewhere. Height brightness and hill shading with light from the north-west, as before.
     */
    private static int[] compose(Job job) {
        int[] result = new int[SIZE * SIZE];
        synchronized (job) {
            for (int z = 0; z < SIZE; z++) {
                for (int x = 0; x < SIZE; x++) {
                    int index = z * SIZE + x;
                    byte state = job.state[index];
                    if (state == UNKNOWN) {
                        result[index] = job.previous != null ? job.previous[index] : BACKGROUND;
                        continue;
                    }
                    int height = job.heights[index];
                    double brightness;
                    if (height < 63) {
                        brightness = 0.55 + 0.45 * Math.max(0.0, Math.min(1.0, (height + 10.0) / 73.0));
                    } else {
                        int westIndex = x > 0 && job.state[index - 1] != UNKNOWN ? index - 1 : index;
                        int northIndex = z > 0 && job.state[index - SIZE] != UNKNOWN ? index - SIZE : index;
                        double slope = ((height - job.heights[westIndex]) + (height - job.heights[northIndex])) * 0.035;
                        brightness = 0.85 + Math.min(0.25, (height - 63) / 400.0) + Math.max(-0.3, Math.min(0.3, slope));
                    }
                    if (state == ROUGH) brightness *= ROUGH_DIM;
                    result[index] = scale(job.biomeColors[index], brightness);
                }
            }
        }
        return result;
    }

    private static int[] dim(int[] colors) {
        int[] result = new int[colors.length];
        for (int i = 0; i < colors.length; i++) result[i] = scale(colors[i], PREVIOUS_DIM);
        return result;
    }

    private static int[] centerOutOrder() {
        Integer[] blocks = new Integer[BLOCKS];
        for (int i = 0; i < BLOCKS; i++) blocks[i] = i;
        double center = BLOCKS_PER_SIDE / 2.0;
        java.util.Arrays.sort(blocks, java.util.Comparator.comparingDouble((Integer block) -> {
            double dx = block % BLOCKS_PER_SIDE + 0.5 - center;
            double dz = block / BLOCKS_PER_SIDE + 0.5 - center;
            return Math.round((dx * dx + dz * dz) * 4.0) / 4.0;
        }).thenComparingDouble(block -> Math.atan2(block / BLOCKS_PER_SIDE + 0.5 - center, block % BLOCKS_PER_SIDE + 0.5 - center)));
        int[] order = new int[BLOCKS];
        for (int i = 0; i < BLOCKS; i++) order[i] = blocks[i];
        return order;
    }

    private static int scale(int color, double brightness) {
        int r = (int) Math.min(255, ((color >> 16) & 0xFF) * brightness);
        int g = (int) Math.min(255, ((color >> 8) & 0xFF) * brightness);
        int b = (int) Math.min(255, (color & 0xFF) * brightness);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }
}
