package com.dafifi.betterworldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

class ServerSettingsTest {
    private static GenerationConfig parse(String json) {
        return ServerSettings.parse(JsonParser.parseString(json).getAsJsonObject());
    }

    @Test
    void presetThenOverrides() {
        GenerationConfig config = parse("{\"preset\": \"archipelago\", \"settings\": {\"temperature\": 0.4}}");
        assertEquals(BuiltInPreset.ARCHIPELAGO.config().oceanAmount(), config.oceanAmount());
        assertEquals(0.4, config.temperature());
        assertEquals(GenerationConfig.ALGORITHM_CURRENT, config.algorithm());
    }

    @Test
    void shareCodesWorkAsPresets() {
        String code = ShareCode.encode(BuiltInPreset.HIGHLANDS.config());
        assertTrue(BuiltInPreset.HIGHLANDS.config().sameValues(parse("{\"preset\": \"" + code + "\"}")));
    }

    @Test
    void unknownPresetsAndBadValuesFallBack() {
        assertTrue(parse("{\"preset\": \"nope\"}").isVanilla());
        assertTrue(parse("{\"settings\": {\"ocean_amount\": \"lots\"}}").isVanilla());
        assertTrue(parse("{}").isVanilla());
    }

    @Test
    void presetJsonRoundTrips() {
        JsonObject json = PresetCodec.toJson(BuiltInPreset.RIVERLANDS.config());
        assertTrue(BuiltInPreset.RIVERLANDS.config().sameValues(PresetCodec.fromJson(json, GenerationConfig.VANILLA)));
    }
}
