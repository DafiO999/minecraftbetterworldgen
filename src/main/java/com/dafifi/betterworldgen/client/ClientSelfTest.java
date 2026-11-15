package com.dafifi.betterworldgen.client;

import com.dafifi.betterworldgen.BetterWorldGeneration;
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
 */
public final class ClientSelfTest {
    private static int ticks;
    private static int stage;
    private static WorldGenerationSettingsScreen settingsScreen;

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
                    next();
                }
                case 3 -> {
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
    private static void openCreateWorld(Minecraft minecraft) throws ReflectiveOperationException {
        Screen parent = BaseScreen.current();
        try {
            CreateWorldScreen.class.getMethod("openFresh", Minecraft.class, Screen.class).invoke(null, minecraft, parent);
        } catch (NoSuchMethodException exception) {
            Runnable onClose = () -> BaseScreen.show(parent);
            CreateWorldScreen.class.getMethod("openFresh", Minecraft.class, Runnable.class).invoke(null, minecraft, onClose);
        }
    }

    private static void screenshot(Minecraft minecraft, String label) {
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
