package com.dafifi.betterworldgen;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.Locale;
import java.util.Optional;

/** JSON form of a set of settings, shared by the preset library and the dedicated server config. */
public final class PresetCodec {
    private PresetCodec() {}

    public static JsonObject toJson(GenerationConfig config) {
        JsonObject values = new JsonObject();
        for (WorldgenSetting setting : WorldgenSetting.all()) values.addProperty(setting.id(), config.get(setting));
        return values;
    }

    /** Applies every recognised value in the object on top of {@code base}; unknown or malformed values are skipped. */
    public static GenerationConfig fromJson(JsonObject values, GenerationConfig base) {
        GenerationConfig config = base;
        for (WorldgenSetting setting : WorldgenSetting.all()) {
            JsonElement element = values.get(setting.id());
            if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
                config = config.with(setting, element.getAsDouble());
            }
        }
        return config;
    }

    /** Resolves a built-in preset id (e.g. {@code archipelago}) or a share code. */
    public static Optional<GenerationConfig> resolvePreset(String name) {
        if (name == null || name.isBlank()) return Optional.empty();
        Optional<GenerationConfig> code = ShareCode.decode(name);
        if (code.isPresent()) return code;
        String id = name.strip().toLowerCase(Locale.ROOT);
        for (BuiltInPreset preset : BuiltInPreset.values()) {
            if (preset.id().equals(id)) return Optional.of(preset.config());
        }
        return Optional.empty();
    }
}
