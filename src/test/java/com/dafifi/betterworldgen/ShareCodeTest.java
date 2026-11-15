package com.dafifi.betterworldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ShareCodeTest {
    @Test
    void everyPresetRoundTrips() {
        for (BuiltInPreset preset : BuiltInPreset.values()) {
            String code = ShareCode.encode(preset.config());
            assertTrue(code.startsWith(ShareCode.PREFIX), code);
            assertTrue(preset.config().sameValues(ShareCode.decode(code).orElseThrow()), preset + " " + code);
        }
    }

    @Test
    void extremeValuesRoundTrip() {
        GenerationConfig config = GenerationConfig.VANILLA;
        for (WorldgenSetting setting : WorldgenSetting.all()) config = config.with(setting, setting.min());
        assertTrue(config.sameValues(ShareCode.decode(ShareCode.encode(config)).orElseThrow()));
    }

    @Test
    void malformedCodesAreRejected() {
        String code = ShareCode.encode(BuiltInPreset.ALPINE.config());
        char last = code.charAt(code.length() - 1);
        String corrupted = code.substring(0, code.length() - 1) + (last == 'A' ? 'B' : 'A');
        assertTrue(ShareCode.decode(corrupted).isEmpty());
        assertTrue(ShareCode.decode("hello").isEmpty());
        assertTrue(ShareCode.decode("BWG1.@@@").isEmpty());
        assertTrue(ShareCode.decode(null).isEmpty());
    }

    @Test
    void codesAreCaseInsensitiveInThePrefixOnly() {
        String code = ShareCode.encode(BuiltInPreset.DESERT_WORLD.config());
        assertEquals(BuiltInPreset.DESERT_WORLD.config().temperature(),
            ShareCode.decode("bwg1." + code.substring(5)).orElseThrow().temperature());
    }
}
