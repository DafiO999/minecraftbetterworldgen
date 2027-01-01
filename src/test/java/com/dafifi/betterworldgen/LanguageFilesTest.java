package com.dafifi.betterworldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LanguageFilesTest {
    private static final List<String> LANGUAGES = List.of("de_de", "es_es", "fr_fr", "pt_br", "ru_ru", "zh_cn");

    private static JsonObject load(String language) throws IOException {
        var stream = LanguageFilesTest.class.getResourceAsStream("/assets/betterworldgen/lang/" + language + ".json");
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    @Test
    void everyTranslationHasExactlyTheEnglishKeys() throws IOException {
        Set<String> english = load("en_us").keySet();
        for (String language : LANGUAGES) assertEquals(english, load(language).keySet(), language);
    }

    @Test
    void everySettingAndPresetIsTranslated() throws IOException {
        JsonObject english = load("en_us");
        for (WorldgenSetting setting : WorldgenSetting.all()) {
            assertTrue(english.has(setting.translationKey()), setting.id());
            assertTrue(english.has(setting.translationKey() + ".tooltip"), setting.id());
        }
        for (BuiltInPreset preset : BuiltInPreset.values()) {
            assertTrue(english.has(preset.translationKey()), preset.id());
            assertTrue(english.has(preset.translationKey() + ".tooltip"), preset.id());
            if (preset.group() != BuiltInPreset.Group.BASIC) assertTrue(english.has(preset.group().translationKey()), preset.id());
        }
        for (WorldgenSetting.Category category : WorldgenSetting.Category.values()) assertTrue(english.has(category.translationKey()));
    }

    /** The cards show which preset is in use by its settings, so no two may have the same. */
    @Test
    void everyPresetIsAWorldOfItsOwn() {
        for (BuiltInPreset one : BuiltInPreset.values()) {
            for (BuiltInPreset other : BuiltInPreset.values()) {
                assertTrue(one == other || !one.config().sameValues(other.config()) && !one.id().equals(other.id()), one + " and " + other);
            }
        }
    }
}
