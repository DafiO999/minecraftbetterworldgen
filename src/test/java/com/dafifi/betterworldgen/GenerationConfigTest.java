package com.dafifi.betterworldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

class GenerationConfigTest {
    @Test
    void vanillaIsVanilla() {
        assertTrue(GenerationConfig.VANILLA.isVanilla());
        for (WorldgenSetting setting : WorldgenSetting.all()) {
            assertEquals(setting.vanilla(), GenerationConfig.VANILLA.get(setting));
        }
        assertFalse(GenerationConfig.VANILLA.needsTerrainWrapper());
    }

    @Test
    void withClampsAndKeepsOtherValues() {
        GenerationConfig config = GenerationConfig.VANILLA.with(WorldgenSetting.OCEAN_AMOUNT, 99).with(WorldgenSetting.TEMPERATURE, -0.5);
        assertEquals(WorldgenSetting.OCEAN_AMOUNT.max(), config.oceanAmount());
        assertEquals(-0.5, config.temperature());
        assertEquals(1.0, config.continentSize());
        assertFalse(config.isVanilla());
        assertSame(config, config.with(WorldgenSetting.TEMPERATURE, -0.5));
    }

    @Test
    void currentAlgorithmNeverNeedsTheTerrainWrapper() {
        GenerationConfig config = BuiltInPreset.ALPINE.config().with(WorldgenSetting.OCEAN_DEPTH, 2.0);
        assertFalse(config.needsTerrainWrapper());
        assertTrue(config.withAlgorithm(GenerationConfig.ALGORITHM_LEGACY).needsTerrainWrapper());
    }

    @Test
    void worldsWithoutDataAreVanilla() {
        JsonObject root = new JsonObject();
        GenerationConfig config = GenerationConfig.fromDynamic(new Dynamic<>(JsonOps.INSTANCE, root).get("BetterWorldGeneration"));
        assertTrue(config.isVanilla());
    }

    @Test
    void worldsFromVersion1KeepTheLegacyAlgorithm() {
        JsonObject saved = new JsonObject();
        saved.addProperty("Version", 1);
        saved.addProperty("ocean_amount", 1.65);
        JsonObject root = new JsonObject();
        root.add("BetterWorldGeneration", saved);
        GenerationConfig config = GenerationConfig.fromDynamic(new Dynamic<>(JsonOps.INSTANCE, root).get("BetterWorldGeneration"));
        assertTrue(config.isLegacy());
        assertEquals(1.65, config.oceanAmount());
        assertEquals(1.0, config.riverWidth(), "settings added later default to Vanilla");
    }

    @Test
    void savedWorldsKeepTheirAlgorithm() {
        for (int version = GenerationConfig.ALGORITHM_LEGACY; version <= GenerationConfig.ALGORITHM_CURRENT; version++) {
            JsonObject saved = new JsonObject();
            saved.addProperty("Version", version);
            saved.addProperty("world_shape", 1);
            JsonObject root = new JsonObject();
            root.add("BetterWorldGeneration", saved);
            GenerationConfig config = GenerationConfig.fromDynamic(new Dynamic<>(JsonOps.INSTANCE, root).get("BetterWorldGeneration"));
            assertEquals(version, config.algorithm());
        }
    }

    @Test
    void settingCodesAreUniqueAndIdsResolve() {
        for (WorldgenSetting setting : WorldgenSetting.all()) {
            assertSame(setting, WorldgenSetting.byCode(setting.code()));
            assertSame(setting, WorldgenSetting.byId(setting.id()));
        }
    }

    @Test
    void typedValuesParse() {
        assertEquals(1.5, WorldgenSetting.OCEAN_AMOUNT.parseEditable("150"));
        assertEquals(1.5, WorldgenSetting.OCEAN_AMOUNT.parseEditable(" 150% "));
        assertEquals(-0.25, WorldgenSetting.TEMPERATURE.parseEditable("-0,25"));
        assertTrue(Double.isNaN(WorldgenSetting.OCEAN_AMOUNT.parseEditable("900")));
        assertTrue(Double.isNaN(WorldgenSetting.OCEAN_AMOUNT.parseEditable("abc")));
        assertEquals("150", WorldgenSetting.OCEAN_AMOUNT.formatEditable(1.5));
        assertEquals("+0.25", WorldgenSetting.TEMPERATURE.formatEditable(0.25));
    }

    @Test
    void plannedMountainsMakeANaturalWorldNonVanillaAndShareTheirOptions() {
        GenerationConfig config = GenerationConfig.VANILLA.with(WorldgenSetting.PLANNED_MOUNTAINS, WorldgenSetting.MOUNTAINS_PLANNED)
            .with(WorldgenSetting.MOUNTAIN_RANGES, 5).with(WorldgenSetting.CONTINENT_COUNT, 9);
        assertFalse(config.isVanilla());
        assertTrue(config.uses(WorldgenSetting.MOUNTAIN_RANGES));
        assertFalse(config.uses(WorldgenSetting.CONTINENT_COUNT));
        GenerationConfig decoded = ShareCode.decode(ShareCode.encode(config)).orElseThrow();
        assertEquals(5, decoded.get(WorldgenSetting.MOUNTAIN_RANGES));
        assertTrue(decoded.hasPlannedMountains());
        // A hidden option of the planned layouts is not shared.
        assertTrue(decoded.isVanilla(WorldgenSetting.CONTINENT_COUNT));
        // Without planned mountains, the mountain options of a Natural world do nothing.
        assertTrue(GenerationConfig.VANILLA.with(WorldgenSetting.MOUNTAIN_RANGES, 5).isVanilla());
    }

    @Test
    void otherModOptionsAloneChangeNothing() {
        GenerationConfig config = GenerationConfig.VANILLA.with(WorldgenSetting.TECTONIC_TERRAIN, WorldgenSetting.MOD_KEEPS_OWN);
        assertTrue(config.isVanilla());
        assertFalse(config.tectonicFollowsLayout());
        assertTrue(GenerationConfig.VANILLA.tectonicFollowsLayout(), "new worlds let the layout drive the other mods");
    }

    @Test
    void worldsSavedBeforeTheModOptionsKeepTheModsOwnGeneration() {
        JsonObject saved = new JsonObject();
        saved.addProperty("Version", 2);
        saved.addProperty("ocean_amount", 1.5);
        JsonObject root = new JsonObject();
        root.add("BetterWorldGeneration", saved);
        GenerationConfig config = GenerationConfig.fromDynamic(new Dynamic<>(JsonOps.INSTANCE, root).get("BetterWorldGeneration"));
        assertFalse(config.tectonicFollowsLayout());
        assertEquals(1.5, config.oceanAmount());
    }

    @Test
    void presetsKeepTheOtherModOptions() {
        GenerationConfig current = GenerationConfig.VANILLA.with(WorldgenSetting.TECTONIC_TERRAIN, WorldgenSetting.MOD_KEEPS_OWN);
        GenerationConfig applied = BuiltInPreset.ARCHIPELAGO.config().withModOptionsOf(current);
        assertFalse(applied.tectonicFollowsLayout());
        assertTrue(applied.sameValues(BuiltInPreset.ARCHIPELAGO.config().with(WorldgenSetting.TECTONIC_TERRAIN, WorldgenSetting.MOD_KEEPS_OWN)));
    }
}
