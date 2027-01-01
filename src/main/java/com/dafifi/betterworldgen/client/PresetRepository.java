package com.dafifi.betterworldgen.client;

import com.dafifi.betterworldgen.BetterWorldGeneration;
import com.dafifi.betterworldgen.GenerationConfig;
import com.dafifi.betterworldgen.PresetCodec;
import com.dafifi.betterworldgen.platform.Platform;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** Named presets and the default preset for new worlds, stored in {@code config/betterworldgen/presets.json}. */
final class PresetRepository {
    private static final int FORMAT_VERSION = 1;
    private static final String FORMAT_VERSION_KEY = "formatVersion";
    private static final String DEFAULT_PRESET_KEY = "defaultPreset";
    private static final String ASK_KEY = "showWhenCreating";
    private static final String PRESETS_KEY = "presets";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private PresetRepository() {}

    private static Path file() {
        return Platform.get().configDir().resolve("betterworldgen").resolve("presets.json");
    }

    static Map<String, GenerationConfig> load() {
        return new LinkedHashMap<>(read().presets());
    }

    static Optional<NamedPreset> loadDefault() {
        PresetData data = read();
        if (data.defaultPresetName() == null) return Optional.empty();
        return Optional.of(new NamedPreset(data.defaultPresetName(), data.presets().get(data.defaultPresetName())));
    }

    static Optional<String> loadDefaultName() {
        return Optional.ofNullable(read().defaultPresetName());
    }

    private static PresetData read() {
        Map<String, GenerationConfig> presets = new LinkedHashMap<>();
        Path file = file();
        if (!Files.isRegularFile(file)) return new PresetData(presets, null, true);
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            boolean structured = root.has(FORMAT_VERSION_KEY) && root.has(PRESETS_KEY) && root.get(PRESETS_KEY).isJsonObject();
            JsonObject presetValues = structured ? root.getAsJsonObject(PRESETS_KEY) : root;
            for (Map.Entry<String, JsonElement> entry : presetValues.entrySet()) {
                if (!entry.getValue().isJsonObject()) continue;
                try {
                    presets.put(entry.getKey(), PresetCodec.fromJson(entry.getValue().getAsJsonObject(), GenerationConfig.VANILLA));
                } catch (RuntimeException exception) {
                    BetterWorldGeneration.LOGGER.warn("Could not load world generation preset {}", entry.getKey(), exception);
                }
            }
            String defaultPresetName = null;
            if (structured && root.has(DEFAULT_PRESET_KEY) && root.get(DEFAULT_PRESET_KEY).isJsonPrimitive()) {
                String candidate = root.get(DEFAULT_PRESET_KEY).getAsString();
                if (presets.containsKey(candidate)) defaultPresetName = candidate;
            }
            boolean ask = !structured || !root.has(ASK_KEY) || !root.get(ASK_KEY).isJsonPrimitive() || root.get(ASK_KEY).getAsBoolean();
            return new PresetData(presets, defaultPresetName, ask);
        } catch (IOException exception) {
            BetterWorldGeneration.LOGGER.warn("Could not read the world generation presets", exception);
        } catch (RuntimeException exception) {
            BetterWorldGeneration.LOGGER.warn("The world generation presets file is damaged", exception);
            keepDamaged(file);
        }
        return new PresetData(presets, null, true);
    }

    /** Puts a file that could not be read aside, so the next save does not wipe presets that could still be repaired. */
    private static void keepDamaged(Path file) {
        try {
            Files.move(file, file.resolveSibling("presets-damaged-" + System.currentTimeMillis() + ".json"));
        } catch (IOException exception) {
            BetterWorldGeneration.LOGGER.warn("Could not keep a copy of the damaged preset file", exception);
        }
    }

    static void save(String name, GenerationConfig config) throws IOException {
        String cleanName = name.trim();
        if (cleanName.isEmpty() || cleanName.length() > 32) throw new IOException("Preset names must contain 1-32 characters");
        PresetData data = read();
        Map<String, GenerationConfig> presets = new LinkedHashMap<>(data.presets());
        presets.put(cleanName, config);
        write(presets, data.defaultPresetName(), data.ask());
    }

    static void delete(String name) throws IOException {
        PresetData data = read();
        Map<String, GenerationConfig> presets = new LinkedHashMap<>(data.presets());
        presets.remove(name);
        String defaultPresetName = name.equals(data.defaultPresetName()) ? null : data.defaultPresetName();
        write(presets, defaultPresetName, data.ask());
    }

    static void setDefault(String name) throws IOException {
        PresetData data = read();
        if (!data.presets().containsKey(name)) throw new IOException("Preset does not exist: " + name);
        write(data.presets(), name, data.ask());
    }

    static void clearDefault() throws IOException {
        PresetData data = read();
        write(data.presets(), null, data.ask());
    }

    /** Whether pressing Create New World first shows the World Generation screen. */
    static boolean asksWhenCreating() {
        return read().ask();
    }

    static void setAsksWhenCreating(boolean ask) throws IOException {
        PresetData data = read();
        write(data.presets(), data.defaultPresetName(), ask);
    }

    private static void write(Map<String, GenerationConfig> presets, String defaultPresetName, boolean ask) throws IOException {
        Path file = file();
        Files.createDirectories(file.getParent());
        JsonObject root = new JsonObject();
        root.addProperty(FORMAT_VERSION_KEY, FORMAT_VERSION);
        if (defaultPresetName != null && presets.containsKey(defaultPresetName)) {
            root.addProperty(DEFAULT_PRESET_KEY, defaultPresetName);
        }
        root.addProperty(ASK_KEY, ask);
        JsonObject presetValues = new JsonObject();
        for (Map.Entry<String, GenerationConfig> entry : presets.entrySet()) {
            presetValues.add(entry.getKey(), PresetCodec.toJson(entry.getValue()));
        }
        root.add(PRESETS_KEY, presetValues);
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        try (Writer writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
            GSON.toJson(root, writer);
        }
        Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
    }

    record NamedPreset(String name, GenerationConfig config) {}

    private record PresetData(Map<String, GenerationConfig> presets, String defaultPresetName, boolean ask) {}
}
