package com.dafifi.betterworldgen.worldgen;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Before Minecraft 26.3 the biome controls apply to a climate sampler when its router names one of the Overworld's
 * density functions as continentalness, temperature or vegetation. Keys are given in their text form.
 */
class OverworldFunctionTest {
    private static String key(String id) {
        return "ResourceKey[minecraft:worldgen/density_function / " + id + "]";
    }

    @Test
    void vanillaOverworldRoutersQualify() {
        assertTrue(OverworldHooks.isOverworldFunction(key("minecraft:overworld/continents")));
        assertTrue(OverworldHooks.isOverworldFunction(key("minecraft:overworld_large_biomes/continents")));
        assertTrue(OverworldHooks.isOverworldFunction(key("minecraft:overworld_amplified/continents")));
    }

    @Test
    void modRoutersThatGoThroughTheirOwnFilesQualify() {
        // Terralith and Tectonic point every router field at their own minecraft:overworld/noise_router/* files.
        assertTrue(OverworldHooks.isOverworldFunction(key("minecraft:overworld/noise_router/continents")));
        assertTrue(OverworldHooks.isOverworldFunction(key("minecraft:overworld/noise_router/temperature")));
    }

    @Test
    void otherFunctionsDoNotQualify() {
        assertFalse(OverworldHooks.isOverworldFunction(null));
        assertFalse(OverworldHooks.isOverworldFunction(key("minecraft:nether/continents")));
        assertFalse(OverworldHooks.isOverworldFunction(key("tectonic:noise/full_continents")));
        assertFalse(OverworldHooks.isOverworldFunction(key("minecraft:overworldly/continents")));
        assertFalse(OverworldHooks.isOverworldFunction("ResourceKey[minecraft:worldgen/noise / minecraft:overworld/continents]"));
    }
}
