package com.dafifi.betterworldgen.client;

import com.dafifi.betterworldgen.BetterWorldGeneration;
import com.dafifi.betterworldgen.BuiltInPreset;
import com.dafifi.betterworldgen.GenerationConfig;
import com.dafifi.betterworldgen.WorldgenSetting;
import java.io.File;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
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
 * <p>After that it also photographs the screen with a designed preset in several tabs and GUI scales
 * (Minecraft caps the scale to what the window allows), logging the scaled size of each shot. Shots with a size lay the
 * screen out as if the window were that small (what large GUI scales give), drawn in the window's top-left corner.
 */
public final class ClientSelfTest {
    private static int ticks;
    private static int stage;
    private static WorldGenerationSettingsScreen settingsScreen;
    private static int shot;
    private static int originalGuiScale;
    private static int benchStart;
    private static int growthShots;

    /** GUI scale, simulated scaled size (0 = the window's) and tab of each extra screenshot, taken with a designed preset. */
    private record Shot(int guiScale, int width, int height, WorldgenSetting.Category category, double tectonic, int natural) {
        /** {@code natural}: 0 keeps the designed preset, 1 switches to a Natural world, 2 to one with planned mountains. */
        Shot(int guiScale, int width, int height, WorldgenSetting.Category category) {
            this(guiScale, width, height, category, WorldgenSetting.MOD_FOLLOWS_LAYOUT, 0);
        }

        Shot(int guiScale, int width, int height, WorldgenSetting.Category category, double tectonic) {
            this(guiScale, width, height, category, tectonic, 0);
        }
    }

    private static final Shot[] SHOTS = {
        new Shot(2, 0, 0, WorldgenSetting.Category.LAYOUT),
        new Shot(2, 320, 240, WorldgenSetting.Category.LAYOUT),
        new Shot(2, 427, 240, WorldgenSetting.Category.MOUNTAINS),
        new Shot(2, 480, 270, WorldgenSetting.Category.TERRAIN),
        new Shot(1, 640, 360, WorldgenSetting.Category.LAYOUT),
        new Shot(1, 854, 480, WorldgenSetting.Category.CLIMATE),
        new Shot(1, 0, 0, WorldgenSetting.Category.LAND_WATER),
        // Only taken when Tectonic is installed: the Other Mods tab, and Tectonic keeping its own terrain.
        new Shot(2, 0, 0, WorldgenSetting.Category.OTHER_MODS),
        new Shot(2, 0, 0, WorldgenSetting.Category.OTHER_MODS, WorldgenSetting.MOD_KEEPS_OWN),
        new Shot(2, 0, 0, WorldgenSetting.Category.TERRAIN, WorldgenSetting.MOD_KEEPS_OWN),
        // A Natural world: its Layout tab, then its Mountains tab without and with planned mountain ranges.
        new Shot(2, 0, 0, WorldgenSetting.Category.LAYOUT, WorldgenSetting.MOD_FOLLOWS_LAYOUT, 1),
        new Shot(2, 0, 0, WorldgenSetting.Category.MOUNTAINS, WorldgenSetting.MOD_FOLLOWS_LAYOUT, 1),
        new Shot(2, 0, 0, WorldgenSetting.Category.MOUNTAINS, WorldgenSetting.MOD_FOLLOWS_LAYOUT, 2),
    };

    private ClientSelfTest() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(ClientSelfTest::onTick);
    }

    private static void onTick(ClientTickEvent.Post event) {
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
                    screenshot(minecraft, "create-world");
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
                        while (shot < SHOTS.length && !SHOTS[shot].category().isAvailable()) shot++;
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
                        settingsScreen.selectCategory(next.category());
                        if (next.width() > 0) resizeScreen(minecraft, settingsScreen, next.width(), next.height());
                        return;
                    }
                    if (ticks < 30 || (settingsScreen.previewProgress() < 1.0F && ticks < 400)) return;
                    Shot current = SHOTS[shot];
                    String label = "scale" + current.guiScale() + (current.width() > 0 ? "-" + current.width() + "x" + current.height() : "")
                        + "-" + current.category().name().toLowerCase(java.util.Locale.ROOT)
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
                    log("result", "ok");
                    minecraft.stop();
                    next();
                }
                default -> { }
            }
        } catch (Throwable throwable) {
            BetterWorldGeneration.LOGGER.error("BWG-SELFTEST result=failed", throwable);
            minecraft.stop();
            stage = 99;
        }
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
