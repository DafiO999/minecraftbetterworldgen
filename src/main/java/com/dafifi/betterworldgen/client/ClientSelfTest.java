package com.dafifi.betterworldgen.client;

import com.dafifi.betterworldgen.BetterWorldGeneration;
import com.dafifi.betterworldgen.BuiltInPreset;
import com.dafifi.betterworldgen.GenerationConfig;
import com.dafifi.betterworldgen.WorldgenRuntime;
import com.dafifi.betterworldgen.WorldgenSetting;
import com.dafifi.betterworldgen.platform.Platform;
import java.io.File;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import org.spongepowered.asm.mixin.MixinEnvironment;

/**
 * Development check, enabled with {@code -Dbetterworldgen.selftest=true} on a client: applies every mixin (client ones
 * included), opens Create World and the World Generation screen, waits for the world preview, saves screenshots to
 * {@code screenshots/} and quits. Logs {@code BWG-SELFTEST} lines like the server test.
 *
 * <p>Then it benchmarks the screen with a designed preset: how long the preview takes for a new config and for a zoom
 * (logged as {@code preview_ms} / {@code preview_zoom_ms}) and, over five seconds, the frame rate and the CPU time per
 * frame spent building the screen ({@code fps}, {@code screen_us}).
 *
 * <p>After that it also photographs the screen with a designed preset in several pages and GUI scales
 * (Minecraft caps the scale to what the window allows), logging the scaled size of each shot. Shots with a size lay the
 * screen out as if the window were that small (what large GUI scales give), drawn in the window's top-left corner.
 *
 * <p>It also presses Create New World twice, which must show the screen first: once to go back, and at the end to create
 * a world with a preset, which that world must then have ({@code created_world}).
 */
public final class ClientSelfTest {
    private static int ticks;
    private static int stage;
    private static Screen firstCreateWorld;
    private static int joined;
    private static WorldGenerationSettingsScreen settingsScreen;
    private static int shot;
    private static int originalGuiScale;
    private static int benchStart;
    private static int growthShots;

    /**
     * GUI scale, simulated scaled size (0 = the window's) and page of each extra screenshot, taken with a designed preset.
     * Without a category it shows the ready-made presets or, with a {@code search}, what that finds (nothing: My Presets).
     */
    private record Shot(int guiScale, int width, int height, WorldgenSetting.Category category, double tectonic, int natural, String search) {
        /** {@code natural}: 0 keeps the designed preset, 1 switches to a Natural world, 2 to one with planned mountains. */
        Shot(int guiScale, int width, int height, WorldgenSetting.Category category, double tectonic, int natural) {
            this(guiScale, width, height, category, tectonic, natural, null);
        }

        Shot(int guiScale, int width, int height, String search) {
            this(guiScale, width, height, null, WorldgenSetting.MOD_FOLLOWS_LAYOUT, 0, search);
        }

        String page() {
            if (this.category != null) return this.category.name().toLowerCase(java.util.Locale.ROOT);
            return this.search == null ? "ready-made" : this.search.isEmpty() ? "my-presets" : "search";
        }

        Shot(int guiScale, int width, int height, WorldgenSetting.Category category) {
            this(guiScale, width, height, category, WorldgenSetting.MOD_FOLLOWS_LAYOUT, 0);
        }

        Shot(int guiScale, int width, int height, WorldgenSetting.Category category, double tectonic) {
            this(guiScale, width, height, category, tectonic, 0);
        }
    }

    /** The preset of the world created at the end. */
    private static final BuiltInPreset CREATED = BuiltInPreset.SURVIVAL_ISLAND;

    private static final Shot[] SHOTS = {
        new Shot(2, 0, 0, (String) null),
        new Shot(2, 320, 240, (String) null),
        new Shot(1, 640, 360, (String) null),
        new Shot(1, 0, 0, (String) null),
        new Shot(2, 0, 0, ""),
        new Shot(1, 640, 360, "island"),
        new Shot(2, 0, 0, WorldgenSetting.Category.LAYOUT),
        new Shot(2, 320, 240, WorldgenSetting.Category.LAYOUT),
        new Shot(2, 427, 240, WorldgenSetting.Category.MOUNTAINS),
        new Shot(2, 480, 270, WorldgenSetting.Category.TERRAIN),
        new Shot(1, 640, 360, WorldgenSetting.Category.LAYOUT),
        new Shot(1, 854, 480, WorldgenSetting.Category.CLIMATE),
        new Shot(1, 0, 0, WorldgenSetting.Category.LAND_WATER),
        // Only taken when Tectonic is installed: the Other Mods page, and Tectonic keeping its own terrain.
        new Shot(2, 0, 0, WorldgenSetting.Category.OTHER_MODS),
        new Shot(2, 0, 0, WorldgenSetting.Category.OTHER_MODS, WorldgenSetting.MOD_KEEPS_OWN),
        new Shot(2, 0, 0, WorldgenSetting.Category.TERRAIN, WorldgenSetting.MOD_KEEPS_OWN),
        // A Natural world: its Layout page, then its Mountains page without and with planned mountain ranges.
        new Shot(2, 0, 0, WorldgenSetting.Category.LAYOUT, WorldgenSetting.MOD_FOLLOWS_LAYOUT, 1),
        new Shot(2, 0, 0, WorldgenSetting.Category.MOUNTAINS, WorldgenSetting.MOD_FOLLOWS_LAYOUT, 1),
        new Shot(2, 0, 0, WorldgenSetting.Category.MOUNTAINS, WorldgenSetting.MOD_FOLLOWS_LAYOUT, 2),
    };

    private ClientSelfTest() {}

    public static void register() {
        Platform.get().onClientTick(ClientSelfTest::onTick);
    }

    private static void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        ticks++;
        try {
            switch (stage) {
                case 0 -> {
                    if (!(BaseScreen.current() instanceof TitleScreen) || ticks < 40) return;
                    MixinEnvironment.getCurrentEnvironment().audit();
                    log("mixins", "applied");
                    openCreateWorld(minecraft);
                    next();
                }
                case 1 -> {
                    if (!(BaseScreen.current() instanceof CreateWorldScreen createWorld) || ticks < 40) return;
                    if (settingsScreen == null) {
                        screenshot(minecraft, "create-world");
                        // Pressing Create New World must open the screen first, once, instead of creating the world.
                        settingsScreen = pressCreate(createWorld);
                        ticks = 0;
                        stage = 10;
                        return;
                    }
                    settingsScreen = new WorldGenerationSettingsScreen(createWorld);
                    BaseScreen.show(settingsScreen);
                    next();
                }
                case 2 -> {
                    if (ticks < 20 || (settingsScreen.previewProgress() < 1.0F && ticks < 600)) return;
                    log("preview", settingsScreen.previewProgress() >= 1.0F ? "complete" : "timed out");
                    screenshot(minecraft, "settings");
                    originalGuiScale = minecraft.options.guiScale().get();
                    settingsScreen.setConfig(BuiltInPreset.CONTINENTS.config());
                    next();
                }
                case 3 -> {
                    // A new designed config: photograph the map filling in, wait for it, then measure five seconds of frames.
                    float progress = settingsScreen.previewProgress();
                    if (growthShots == 0 && progress >= 0.05F && progress < 1.0F || growthShots == 1 && progress >= 0.4F && progress < 1.0F) {
                        screenshot(minecraft, "preview-growing-" + Math.round(progress * 100));
                        growthShots++;
                    }
                    if (ticks < 5 || (progress < 1.0F && ticks < 600)) return;
                    if (benchStart == 0) {
                        log("preview_ms", Long.toString(settingsScreen.lastPreviewMillis()));
                        log("preview_coarse_ms", Long.toString(settingsScreen.lastCoarsePreviewMillis()));
                        settingsScreen.takeAverageRenderMicros();
                        benchStart = ticks;
                        return;
                    }
                    if (ticks - benchStart < 100) return;
                    log("fps", Integer.toString(minecraft.getFps()));
                    log("screen_us", String.format(java.util.Locale.ROOT, "%.0f", settingsScreen.takeAverageRenderMicros()));
                    settingsScreen.zoomPreview(-1);
                    next();
                }
                case 4 -> {
                    // Same config, one zoom step in.
                    if (ticks < 5 || (settingsScreen.previewProgress() < 1.0F && ticks < 600)) return;
                    log("preview_zoom_ms", Long.toString(settingsScreen.lastPreviewMillis()));
                    next();
                }
                case 5 -> {
                    // Set up the next shot, then wait for the preview before taking it.
                    if (ticks == 1) {
                        while (shot < SHOTS.length && SHOTS[shot].category() != null && !SHOTS[shot].category().isAvailable()) shot++;
                        if (shot >= SHOTS.length) {
                            minecraft.options.guiScale().set(originalGuiScale);
                            resize(minecraft);
                            next();
                            return;
                        }
                        Shot next = SHOTS[shot];
                        GenerationConfig config = next.natural() == 0 ? settingsScreen.getConfig()
                            : GenerationConfig.VANILLA.with(WorldgenSetting.PLANNED_MOUNTAINS, next.natural() == 2
                                ? WorldgenSetting.MOUNTAINS_PLANNED : WorldgenSetting.MOUNTAINS_NATURAL);
                        settingsScreen.setConfig(config.with(WorldgenSetting.TECTONIC_TERRAIN, next.tectonic()));
                        minecraft.options.guiScale().set(next.guiScale());
                        resize(minecraft);
                        if (next.search() == null) settingsScreen.selectCategory(next.category());
                        else settingsScreen.showSearch(next.search());
                        if (next.width() > 0) resizeScreen(minecraft, settingsScreen, next.width(), next.height());
                        return;
                    }
                    if (ticks < 30 || ((settingsScreen.previewProgress() < 1.0F || !settingsScreen.presetMapsComplete()) && ticks < 1200)) return;
                    Shot current = SHOTS[shot];
                    String label = "scale" + current.guiScale() + (current.width() > 0 ? "-" + current.width() + "x" + current.height() : "")
                        + "-" + current.page()
                        + (current.tectonic() == WorldgenSetting.MOD_KEEPS_OWN ? "-tectonic-own" : "")
                        + (current.natural() == 1 ? "-natural" : current.natural() == 2 ? "-natural-planned" : "");
                    log("shot_" + label, settingsScreen.width + "x" + settingsScreen.height);
                    screenshot(minecraft, label);
                    shot++;
                    ticks = 0;
                    if (shot >= SHOTS.length) {
                        minecraft.options.guiScale().set(originalGuiScale);
                        resize(minecraft);
                        next();
                    }
                }
                case 6 -> {
                    if (ticks < 20) return;
                    // Create a world the way players do: pick a preset on the screen that opens, and create.
                    settingsScreen.onClose();
                    firstCreateWorld = BaseScreen.current();
                    openCreateWorld(minecraft);
                    next();
                }
                case 7 -> {
                    if (!(BaseScreen.current() instanceof CreateWorldScreen createWorld) || createWorld == firstCreateWorld || ticks < 20) return;
                    settingsScreen = pressCreate(createWorld);
                    settingsScreen.setConfig(CREATED.config());
                    settingsScreen.createWorld();
                    next();
                }
                case 8 -> {
                    if (ticks > 2400) throw new IllegalStateException("The world was not created");
                    if (minecraft.player == null || minecraft.level == null) return;
                    // Give the world a few seconds to appear.
                    if (joined == 0) joined = ticks;
                    if (ticks - joined < 120) return;
                    if (!WorldgenRuntime.active().config().sameValues(CREATED.config())) throw new IllegalStateException("The world did not get the chosen preset");
                    log("created_world", CREATED.id());
                    screenshot(minecraft, "created-world");
                    log("result", "ok");
                    next();
                }
                case 9 -> {
                    if (ticks < 20) return;
                    minecraft.stop();
                    stage = 99;
                }
                case 10 -> {
                    if (ticks < 20 || (!settingsScreen.presetMapsComplete() && ticks < 1200)) return;
                    log("preset_maps_ticks", settingsScreen.presetMapsComplete() ? Integer.toString(ticks) : "timed out");
                    screenshot(minecraft, "ask-first");
                    settingsScreen.onClose();
                    if (!(BaseScreen.current() instanceof CreateWorldScreen createWorld)) throw new IllegalStateException("Back did not return to Create World");
                    if (WorldGenerationSettingsScreen.askFirst(createWorld, () -> { })) throw new IllegalStateException("The screen was shown twice");
                    log("ask_first", "ok");
                    stage = 1;
                    ticks = 30;
                }
                default -> { }
            }
        } catch (Throwable throwable) {
            BetterWorldGeneration.LOGGER.error("BWG-SELFTEST result=failed", throwable);
            minecraft.stop();
            stage = 99;
        }
    }

    /** Creates the world as the button does, which must show the World Generation screen instead. */
    private static WorldGenerationSettingsScreen pressCreate(CreateWorldScreen createWorld) throws ReflectiveOperationException {
        java.lang.reflect.Method create = CreateWorldScreen.class.getDeclaredMethod("onCreate");
        create.setAccessible(true);
        create.invoke(createWorld);
        if (BaseScreen.current() instanceof WorldGenerationSettingsScreen asked) return asked;
        throw new IllegalStateException("Create New World did not show the World Generation screen");
    }

    private static void next() {
        stage++;
        ticks = 0;
    }

    /** {@code openFresh(Minecraft, Screen)} became {@code openFresh(Minecraft, Runnable)} in 1.21.11. */
    static void openCreateWorld(Minecraft minecraft) throws ReflectiveOperationException {
        Screen parent = BaseScreen.current();
        try {
            CreateWorldScreen.class.getMethod("openFresh", Minecraft.class, Screen.class).invoke(null, minecraft, parent);
        } catch (NoSuchMethodException exception) {
            Runnable onClose = () -> BaseScreen.show(parent);
            CreateWorldScreen.class.getMethod("openFresh", Minecraft.class, Runnable.class).invoke(null, minecraft, onClose);
        }
    }

    /** Applies a changed GUI scale: {@code resizeDisplay()} in 1.21, {@code resizeGui()} in 26.x. */
    private static void resize(Minecraft minecraft) throws ReflectiveOperationException {
        try {
            Minecraft.class.getMethod("resizeDisplay").invoke(minecraft);
        } catch (NoSuchMethodException exception) {
            Minecraft.class.getMethod("resizeGui").invoke(minecraft);
        }
    }

    /** Lays a screen out for another size: {@code resize(Minecraft, int, int)} in 1.21, {@code resize(int, int)} in 26.x. */
    private static void resizeScreen(Minecraft minecraft, Screen screen, int width, int height) throws ReflectiveOperationException {
        try {
            Screen.class.getMethod("resize", Minecraft.class, int.class, int.class).invoke(screen, minecraft, width, height);
        } catch (NoSuchMethodException exception) {
            Screen.class.getMethod("resize", int.class, int.class).invoke(screen, width, height);
        }
    }

    static void screenshot(Minecraft minecraft, String label) {
        //#if MC >= 26.2
        //$$ Screenshot.grab(minecraft, false);
        //$$ log("screenshot_" + label, "saved");
        //#else
        File directory = minecraft.gameDirectory;
        Screenshot.grab(directory, minecraft.getMainRenderTarget(), message -> log("screenshot_" + label, message.getString()));
        //#endif
    }

    private static void log(String key, String value) {
        BetterWorldGeneration.LOGGER.info("BWG-SELFTEST {}={}", key, value);
    }
}
