package com.dafifi.betterworldgen.client;

import com.dafifi.betterworldgen.BetterWorldGeneration;
import com.dafifi.betterworldgen.GenerationConfig;
import com.dafifi.betterworldgen.WorldgenSetting;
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
import net.minecraftforge.fml.loading.FMLPaths;

final class PresetRepository {
    private static final int FORMAT_VERSION = 1;
    private static final String FORMAT_VERSION_KEY = "formatVersion";
    private static final String DEFAULT_PRESET_KEY = "defaultPreset";
    private static final String PRESETS_KEY = "presets";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FMLPaths.CONFIGDIR.get().resolve("betterworldgen").resolve("presets.json");

    private PresetRepository() {}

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
        if (!Files.isRegularFile(FILE)) return new PresetData(presets, null);
        try (Reader reader = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            boolean structured = root.has(FORMAT_VERSION_KEY) && root.has(PRESETS_KEY) && root.get(PRESETS_KEY).isJsonObject();
            JsonObject presetValues = structured ? root.getAsJsonObject(PRESETS_KEY) : root;
            for (Map.Entry<String, JsonElement> entry : presetValues.entrySet()) {
                if (!entry.getValue().isJsonObject()) continue;
                try {
                    GenerationConfig config = GenerationConfig.VANILLA;
                    JsonObject values = entry.getValue().getAsJsonObject();
                    for (WorldgenSetting setting : WorldgenSetting.values()) {
                        if (values.has(setting.id())) config = config.with(setting, values.get(setting.id()).getAsDouble());
                    }
                    presets.put(entry.getKey(), config);
                } catch (RuntimeException exception) {
                    BetterWorldGeneration.LOGGER.warn("Could not load world generation preset {}", entry.getKey(), exception);
                }
            }
            String defaultPresetName = null;
            if (structured && root.has(DEFAULT_PRESET_KEY) && root.get(DEFAULT_PRESET_KEY).isJsonPrimitive()) {
                String candidate = root.get(DEFAULT_PRESET_KEY).getAsString();
                if (presets.containsKey(candidate)) defaultPresetName = candidate;
            }
            return new PresetData(presets, defaultPresetName);
        } catch (Exception exception) {
            BetterWorldGeneration.LOGGER.warn("Could not load world generation presets", exception);
        }
        return new PresetData(presets, null);
    }

    static void save(String name, GenerationConfig config) throws IOException {
        String cleanName = name.trim();
        if (cleanName.isEmpty() || cleanName.length() > 32) throw new IOException("Preset names must contain 1-32 characters");
        PresetData data = read();
        Map<String, GenerationConfig> presets = new LinkedHashMap<>(data.presets());
        presets.put(cleanName, config);
        write(presets, data.defaultPresetName());
    }

    static void delete(String name) throws IOException {
        PresetData data = read();
        Map<String, GenerationConfig> presets = new LinkedHashMap<>(data.presets());
        presets.remove(name);
        String defaultPresetName = name.equals(data.defaultPresetName()) ? null : data.defaultPresetName();
        write(presets, defaultPresetName);
    }

    static void setDefault(String name) throws IOException {
        PresetData data = read();
        if (!data.presets().containsKey(name)) throw new IOException("Preset does not exist: " + name);
        write(data.presets(), name);
    }

    static void clearDefault() throws IOException {
        PresetData data = read();
        write(data.presets(), null);
    }

    private static void write(Map<String, GenerationConfig> presets, String defaultPresetName) throws IOException {
        Files.createDirectories(FILE.getParent());
        JsonObject root = new JsonObject();
        root.addProperty(FORMAT_VERSION_KEY, FORMAT_VERSION);
        if (defaultPresetName != null && presets.containsKey(defaultPresetName)) {
            root.addProperty(DEFAULT_PRESET_KEY, defaultPresetName);
        }
        JsonObject presetValues = new JsonObject();
        for (Map.Entry<String, GenerationConfig> entry : presets.entrySet()) {
            JsonObject values = new JsonObject();
            for (WorldgenSetting setting : WorldgenSetting.values()) {
                values.addProperty(setting.id(), entry.getValue().get(setting));
            }
            presetValues.add(entry.getKey(), values);
        }
        root.add(PRESETS_KEY, presetValues);
        Path temporary = FILE.resolveSibling(FILE.getFileName() + ".tmp");
        try (Writer writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
            GSON.toJson(root, writer);
        }
        Files.move(temporary, FILE, StandardCopyOption.REPLACE_EXISTING);
    }

    record NamedPreset(String name, GenerationConfig config) {}

    private record PresetData(Map<String, GenerationConfig> presets, String defaultPresetName) {}
}
