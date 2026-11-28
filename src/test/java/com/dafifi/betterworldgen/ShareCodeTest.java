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
        config = config.with(WorldgenSetting.WORLD_SHAPE, WorldgenSetting.SHAPE_ISLAND_MAP);
        assertTrue(config.sameValues(ShareCode.decode(ShareCode.encode(config)).orElseThrow()));
    }

    @Test
    void malformedCodesAreRejected() {
        String code = ShareCode.encode(BuiltInPreset.ALPINE.config());
        int middle = ShareCode.PREFIX.length() + 2;
        char changed = code.charAt(middle) == 'A' ? 'B' : 'A';
        String corrupted = code.substring(0, middle) + changed + code.substring(middle + 1);
        assertTrue(ShareCode.decode(corrupted).isEmpty());
        assertTrue(ShareCode.decode("hello").isEmpty());
        assertTrue(ShareCode.decode("BWG1.@@@").isEmpty());
        assertTrue(ShareCode.decode(null).isEmpty());
    }

    @Test
    void codesAreCaseInsensitiveInThePrefixOnly() {
        String code = ShareCode.encode(BuiltInPreset.DESERT_WORLD.config());
        assertEquals(BuiltInPreset.DESERT_WORLD.config().temperature(),
            ShareCode.decode("bwg2." + code.substring(5)).orElseThrow().temperature());
    }

    @Test
    void version1CodesStillDecode() {
        // ocean_amount (code 0) = 1.65 and temperature (code 7) = -0.5, in the 3-bytes-per-value format of mod 1.1.0.
        byte[] payload = {0, 0, (byte) 165, 7, (byte) 0xFF, (byte) 0xCE};
        byte[] data = java.util.Arrays.copyOf(payload, payload.length + 1);
        int sum = 0x5A;
        for (byte b : payload) sum = (sum * 31 + (b & 0xFF)) & 0xFF;
        data[payload.length] = (byte) sum;
        GenerationConfig config = ShareCode.decode("BWG1." + java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(data)).orElseThrow();
        assertEquals(1.65, config.oceanAmount());
        assertEquals(-0.5, config.temperature());
    }

    @Test
    void designsWithLargeBlockValuesRoundTrip() {
        GenerationConfig config = BuiltInPreset.PANGAEA.config().with(WorldgenSetting.WORLD_SIZE, 32768)
            .with(WorldgenSetting.LAYOUT_SEED, 9876);
        GenerationConfig decoded = ShareCode.decode(ShareCode.encode(config)).orElseThrow();
        assertTrue(config.sameValues(decoded));
        assertEquals(32768, decoded.get(WorldgenSetting.WORLD_SIZE));
    }
}
