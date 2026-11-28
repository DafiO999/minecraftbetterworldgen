package com.dafifi.betterworldgen.client;

import com.dafifi.betterworldgen.BetterWorldGeneration;
import com.dafifi.betterworldgen.GenerationConfig;
import com.dafifi.betterworldgen.ServerSettings;
import com.dafifi.betterworldgen.worldgen.PreviewSampler;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Development tool for mod page screenshots, enabled with {@code -Dbetterworldgen.showcase=<scenes.json>} and
 * {@code -Dbetterworldgen.showcase.scene=<name>} on a client. One scene per launch:
 *
 * <ol>
 *   <li>creates a creative world with the scene's seed and settings through the real Create World path;</li>
 *   <li>writes a scouting map ({@code <scene>-map.png}, biomes shaded by height, a grid line every 512 blocks) and the
 *       highest peaks ({@code <scene>-peaks.txt}) to the scene file's folder, sampled with the preview sampler;</li>
 *   <li>for every camera: spectator mode, teleport, time of day, waits until the chunks around stop changing, hides
 *       the HUD and takes a screenshot; then quits.</li>
 * </ol>
 *
 * <p>A camera is {@code {"from": [x, z], "fromAbove": 40, "at": [x, z], "atAbove": 0, "time": 1000}}: heights are
 * measured from the surface (or sea level over water) at that spot, so the camera never ends up inside a mountain.
 * {@code fromY} / {@code atY} give absolute heights instead.
 */
public final class ClientShowcase {
    private static final int SEA_LEVEL = 63;
    private static final double EYE_HEIGHT = 1.62;

    private static int ticks;
    private static int stage;
    private static Path folder;
    private static JsonObject scene;
    private static String name;
    private static PreviewSampler sampler;
    private static final List<double[]> cameras = new ArrayList<>();
    private static final List<Integer> times = new ArrayList<>();
    private static int camera;
    private static int lastSections = -1;
    private static int stableTicks;

    private ClientShowcase() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(ClientShowcase::onTick);
    }

    private static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ticks++;
        try {
            switch (stage) {
                case 0 -> {
                    if (!(BaseScreen.current() instanceof TitleScreen) || ticks < 40) return;
                    loadScene();
                    ClientSelfTest.openCreateWorld(minecraft);
                    next();
                }
                case 1 -> {
                    if (!(BaseScreen.current() instanceof CreateWorldScreen createWorld) || ticks < 20) return;
                    WorldCreationUiState state = createWorld.getUiState();
                    state.setName("Showcase " + name);
                    state.setSeed(scene.get("seed").getAsString());
                    state.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
                    GenerationConfig config = ServerSettings.parse(scene);
                    ClientDraftConfigs.set(createWorld, config);
                    log("config", config.summary());
                    WorldCreationContext context = state.getSettings();
                    long seed = context.options().seed();
                    sampler = PreviewSampler.create(context.selectedDimensions().overworld(), context.worldgenLoadContext(), config, seed);
                    scout();
                    placeCameras();
                    if (cameras.isEmpty()) {
                        log("result", "scouted only");
                        minecraft.stop();
                        stage = 99;
                        return;
                    }
                    Method create = CreateWorldScreen.class.getDeclaredMethod("onCreate");
                    create.setAccessible(true);
                    create.invoke(createWorld);
                    next();
                }
                case 2 -> {
                    if (minecraft.player == null || minecraft.level == null || ticks < 60) return;
                    minecraft.options.renderDistance().set(scene.has("renderDistance") ? scene.get("renderDistance").getAsInt() : 24);
                    minecraft.options.fov().set(scene.has("fov") ? scene.get("fov").getAsInt() : 75);
                    // The server only sends chunks within the view distance the client last reported.
                    try {
                        minecraft.options.getClass().getMethod("broadcastOptions").invoke(minecraft.options);
                    } catch (ReflectiveOperationException exception) {
                        log("warning", "could not report the render distance: " + exception);
                    }
                    //#if MC >= 26.2
                    //$$ if (!minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle();
                    //#else
                    minecraft.options.hideGui = true;
                    //#endif
                    command(minecraft, "gamemode spectator");
                    command(minecraft, "weather clear 1000000");
                    next();
                }
                case 3 -> {
                    // Move to the next camera and wait until the chunks around it stop changing.
                    double[] c = cameras.get(camera);
                    if (ticks == 1) {
                        command(minecraft, String.format(Locale.ROOT, "tp @s %.2f %.2f %.2f %.1f %.1f", c[0], c[1], c[2], c[3], c[4]));
                        lastSections = -1;
                        stableTicks = 0;
                    }
                    if (ticks % 20 == 0) command(minecraft, "time set " + times.get(camera));
                    // Ready when most of the render distance circle is loaded and neither the loaded chunks nor the
                    // compiled sections changed for eight seconds.
                    int chunks = minecraft.level.getChunkSource().getLoadedChunksCount();
                    int progress = chunks * 100_000 + Math.max(0, renderedSections(minecraft));
                    stableTicks = progress == lastSections ? stableTicks + 1 : 0;
                    lastSections = progress;
                    int distance = minecraft.options.renderDistance().get();
                    boolean mostlyLoaded = chunks >= Math.PI * distance * distance * 0.85;
                    int maxWait = scene.has("wait") ? scene.get("wait").getAsInt() : 2400;
                    if (ticks % 200 == 0) log("loading", chunks + " chunks, " + renderedSections(minecraft) + " sections");
                    if (ticks < 200 || ((!mostlyLoaded || stableTicks < 160) && ticks < maxWait)) return;
                    log("loaded", chunks + " chunks after " + ticks + " ticks");
                    command(minecraft, "time set " + times.get(camera));
                    next();
                    stage = 4;
                }
                case 4 -> {
                    if (ticks < 10) return;
                    ClientSelfTest.screenshot(minecraft, name + "-" + (camera + 1));
                    camera++;
                    if (camera < cameras.size()) {
                        next();
                        stage = 3;
                    } else {
                        next();
                        stage = 5;
                    }
                }
                case 5 -> {
                    if (ticks < 20) return;
                    log("result", "ok");
                    minecraft.stop();
                    stage = 99;
                }
                default -> { }
            }
        } catch (Throwable throwable) {
            BetterWorldGeneration.LOGGER.error("BWG-SHOWCASE result=failed", throwable);
            minecraft.stop();
            stage = 99;
        }
    }

    private static void next() {
        stage++;
        ticks = 0;
    }

    private static void loadScene() throws IOException {
        Path file = Path.of(System.getProperty("betterworldgen.showcase"));
        folder = file.toAbsolutePath().getParent();
        name = System.getProperty("betterworldgen.showcase.scene");
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            for (JsonElement element : JsonParser.parseReader(reader).getAsJsonArray()) {
                JsonObject candidate = element.getAsJsonObject();
                if (candidate.get("name").getAsString().equals(name)) scene = candidate;
            }
        }
        if (scene == null) throw new IllegalArgumentException("No scene named " + name + " in " + file);
    }

    /** Writes a shaded biome map around the scene's center and the highest peaks on it. */
    private static void scout() throws Exception {
        int size = 256;
        int step = scene.has("mapStep") ? scene.get("mapStep").getAsInt() : 16;
        int centerX = scene.has("mapCenter") ? scene.getAsJsonArray("mapCenter").get(0).getAsInt() : 0;
        int centerZ = scene.has("mapCenter") ? scene.getAsJsonArray("mapCenter").get(1).getAsInt() : 0;
        int[] heights = new int[size * size];
        int[] colors = new int[size * size];
        String[] biomes = new String[size * size];
        ExecutorService pool = Executors.newFixedThreadPool(Math.max(1, Runtime.getRuntime().availableProcessors() - 2));
        for (int row = 0; row < size; row++) {
            int z = row;
            pool.execute(() -> {
                for (int x = 0; x < size; x++) {
                    PreviewSampler.Column column = sampler.column(centerX + (x - size / 2) * step, centerZ + (z - size / 2) * step);
                    heights[z * size + x] = column.height();
                    biomes[z * size + x] = column.biome();
                    colors[z * size + x] = BiomeColors.of(column.biome(), column.height() < sampler.seaLevel());
                }
            });
        }
        pool.shutdown();
        pool.awaitTermination(10, TimeUnit.MINUTES);

        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        for (int z = 0; z < size; z++) {
            for (int x = 0; x < size; x++) {
                int index = z * size + x;
                int height = heights[index];
                double brightness;
                if (height < SEA_LEVEL) {
                    brightness = 0.55 + 0.45 * Math.max(0.0, Math.min(1.0, (height + 10.0) / 73.0));
                } else {
                    int west = heights[z * size + Math.max(0, x - 1)];
                    int north = heights[Math.max(0, z - 1) * size + x];
                    brightness = 0.85 + Math.min(0.25, (height - 63) / 400.0) + Math.max(-0.3, Math.min(0.3, ((height - west) + (height - north)) * 0.035));
                }
                int color = colors[index];
                int r = (int) Math.min(255, ((color >> 16) & 0xFF) * brightness);
                int g = (int) Math.min(255, ((color >> 8) & 0xFF) * brightness);
                int b = (int) Math.min(255, (color & 0xFF) * brightness);
                int blockX = centerX + (x - size / 2) * step;
                int blockZ = centerZ + (z - size / 2) * step;
                boolean grid = Math.floorMod(blockX, 512) < step || Math.floorMod(blockZ, 512) < step;
                if (grid) {
                    r = r * 3 / 4;
                    g = g * 3 / 4;
                    b = b * 3 / 4;
                }
                if (blockX == 0 || blockZ == 0) r = g = b = 0;
                image.setRGB(x, z, r << 16 | g << 8 | b);
            }
        }
        ImageIO.write(image, "png", folder.resolve(name + "-map.png").toFile());

        // Highest peaks, at least 400 blocks apart.
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < heights.length; i++) order.add(i);
        order.sort((a, b) -> Integer.compare(heights[b], heights[a]));
        StringBuilder text = new StringBuilder(String.format(Locale.ROOT,
            "map: %dx%d px, %d blocks/px, center %d %d, x = %d + (px - 128) * %d, z = %d + (py - 128) * %d%n",
            size, size, step, centerX, centerZ, centerX, step, centerZ, step));
        List<int[]> peaks = new ArrayList<>();
        for (int index : order) {
            int x = centerX + (index % size - size / 2) * step;
            int z = centerZ + (index / size - size / 2) * step;
            boolean far = true;
            for (int[] peak : peaks) far &= (long) (peak[0] - x) * (peak[0] - x) + (long) (peak[1] - z) * (peak[1] - z) > 400L * 400L;
            if (!far) continue;
            peaks.add(new int[] {x, z});
            text.append(String.format(Locale.ROOT, "peak %d: x=%d z=%d height=%d %s%n", peaks.size(), x, z, heights[index], biomes[index]));
            if (peaks.size() >= 12) break;
        }
        Files.writeString(folder.resolve(name + "-peaks.txt"), text.toString());
        log("scouted", folder.resolve(name + "-map.png").toString());
    }

    /** Turns the scene's camera specs into teleport positions and angles. */
    private static void placeCameras() {
        if (!scene.has("cameras")) return;
        JsonArray specs = scene.getAsJsonArray("cameras");
        for (JsonElement element : specs) {
            JsonObject spec = element.getAsJsonObject();
            double fromX = spec.getAsJsonArray("from").get(0).getAsDouble();
            double fromZ = spec.getAsJsonArray("from").get(1).getAsDouble();
            double atX = spec.getAsJsonArray("at").get(0).getAsDouble();
            double atZ = spec.getAsJsonArray("at").get(1).getAsDouble();
            double fromY = spec.has("fromY") ? spec.get("fromY").getAsDouble()
                : surface(fromX, fromZ) + (spec.has("fromAbove") ? spec.get("fromAbove").getAsDouble() : 40);
            double atY = spec.has("atY") ? spec.get("atY").getAsDouble()
                : surface(atX, atZ) + (spec.has("atAbove") ? spec.get("atAbove").getAsDouble() : 0);
            double dx = atX - fromX;
            double dz = atZ - fromZ;
            double yaw = Math.toDegrees(Math.atan2(-dx, dz));
            double pitch = -Math.toDegrees(Math.atan2(atY - fromY, Math.sqrt(dx * dx + dz * dz)));
            cameras.add(new double[] {fromX, fromY - EYE_HEIGHT, fromZ, yaw, pitch});
            times.add(spec.has("time") ? spec.get("time").getAsInt() : 1000);
            log("camera", String.format(Locale.ROOT, "%.0f %.0f %.0f yaw %.1f pitch %.1f", fromX, fromY, fromZ, yaw, pitch));
        }
    }

    private static double surface(double x, double z) {
        return Math.max(SEA_LEVEL, sampler.column((int) Math.round(x), (int) Math.round(z)).height());
    }

    private static void command(Minecraft minecraft, String command) {
        minecraft.player.connection.sendCommand(command);
    }

    /**
     * Compiled chunk sections around the camera, from the renderer's debug counter (on the level renderer up to 26.2,
     * on the level extractor in 26.3); -1 if it cannot be read.
     */
    private static int renderedSections(Minecraft minecraft) {
        try {
            Object owner = minecraft.levelRenderer;
            Method count;
            try {
                count = owner.getClass().getMethod("countRenderedSections");
            } catch (NoSuchMethodException moved) {
                owner = Minecraft.class.getField("levelExtractor").get(minecraft);
                count = owner.getClass().getMethod("countRenderedSections");
            }
            return ((Number) count.invoke(owner)).intValue();
        } catch (ReflectiveOperationException | RuntimeException exception) {
            return -1;
        }
    }

    private static void log(String key, String value) {
        BetterWorldGeneration.LOGGER.info("BWG-SHOWCASE {}={}", key, value);
    }
}
