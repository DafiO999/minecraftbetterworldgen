package com.dafifi.betterworldgen;

import com.dafifi.betterworldgen.compat.Compat;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import net.neoforged.fml.loading.FMLPaths;

/**
 * Settings for worlds that a dedicated server creates itself, read from {@code config/betterworldgen/server.json}.
 * Existing worlds always keep the settings saved in their own {@code level.dat}.
 */
public final class ServerSettings {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private ServerSettings() {}

    public static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("betterworldgen").resolve("server.json");
    }

    /** The settings for a world created without the Create World screen: the server file on dedicated servers. */
    public static GenerationConfig newWorldConfig() {
        if (!Compat.isDedicatedServer()) return GenerationConfig.VANILLA;
        Path file = file();
        if (!Files.isRegularFile(file)) {
            writeDefault(file);
            return GenerationConfig.VANILLA;
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            GenerationConfig config = parse(JsonParser.parseReader(reader).getAsJsonObject());
            BetterWorldGeneration.LOGGER.info("New world uses settings from {}: {}", file, config.summary());
            return config;
        } catch (Exception exception) {
            BetterWorldGeneration.LOGGER.error("Could not read {}; the new world uses Vanilla generation", file, exception);
            return GenerationConfig.VANILLA;
        }
    }

    public static GenerationConfig parse(JsonObject root) {
        GenerationConfig config = GenerationConfig.VANILLA;
        if (root.has("preset") && root.get("preset").isJsonPrimitive()) {
            String preset = root.get("preset").getAsString();
            config = PresetCodec.resolvePreset(preset).orElseGet(() -> {
                BetterWorldGeneration.LOGGER.warn("Unknown preset or share code \"{}\" in server.json; using Vanilla", preset);
                return GenerationConfig.VANILLA;
            });
        }
        if (root.has("settings") && root.get("settings").isJsonObject()) {
            config = PresetCodec.fromJson(root.getAsJsonObject("settings"), config);
        }
        // Undocumented, for automated tests: generate with an older algorithm to check backwards compatibility.
        if (root.has("algorithm") && root.get("algorithm").isJsonPrimitive()) {
            config = config.withAlgorithm(root.get("algorithm").getAsInt());
        }
        return config;
    }

    private static void writeDefault(Path file) {
        JsonObject root = new JsonObject();
        root.addProperty("formatVersion", 1);
        JsonArray help = new JsonArray();
        help.add("Generation settings for worlds this dedicated server creates. Existing worlds keep the settings in their level.dat.");
        help.add("'preset' is a built-in preset id or a share code (BWG1....) copied from the in-game Saved Presets screen.");
        help.add("Values in 'settings' override the preset. Remove a value to keep the preset's value.");
        help.add("world_shape: 0 = Natural (Minecraft places the land), 1 = Endless, 2 = Region (normal land outside), 3 = Island map (ocean outside).");
        help.add("planned_mountains (Natural layout only): 0 = Minecraft's own mountains, 1 = also add the planned mountain ranges and highlands.");
        help.add("tectonic_terrain (only with Tectonic): 0 = Tectonic's land follows your layout and terrain settings, "
            + "1 = Tectonic keeps its own terrain and only roughness, beach width and climate apply.");
        StringBuilder presets = new StringBuilder("Built-in presets:");
        for (BuiltInPreset preset : BuiltInPreset.values()) presets.append(' ').append(preset.id());
        help.add(presets.toString());
        for (WorldgenSetting setting : WorldgenSetting.all()) {
            help.add(String.format(Locale.ROOT, "%s: %.2f to %.2f, vanilla %.2f", setting.id(), setting.min(), setting.max(),
                setting.vanilla()));
        }
        root.add("help", help);
        root.addProperty("preset", "vanilla");
        root.add("settings", new JsonObject());
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(root), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            BetterWorldGeneration.LOGGER.warn("Could not write {}", file, exception);
        }
    }
}
