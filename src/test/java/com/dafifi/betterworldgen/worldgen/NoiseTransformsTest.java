package com.dafifi.betterworldgen.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dafifi.betterworldgen.GenerationConfig;
import com.dafifi.betterworldgen.WorldgenSetting;
import java.util.function.DoubleUnaryOperator;
import org.junit.jupiter.api.Test;

class NoiseTransformsTest {
    private static final GenerationConfig V = GenerationConfig.VANILLA;

    @Test
    void vanillaIsTheIdentity() {
        for (double value = -1.5; value <= 1.5; value += 0.01) {
            assertEquals(value, NoiseTransforms.weirdness(value, V), 1e-12);
            assertEquals(value, NoiseTransforms.erosion(value, V), 1e-12);
            assertEquals(value, NoiseTransforms.offset(value, V), 1e-12);
            assertEquals(value, NoiseTransforms.beachContinentalness(value, V), 1e-12);
            assertEquals(value, NoiseTransforms.tectonicErosion(value, V), 1e-12);
            assertEquals(value, NoiseTransforms.tectonicRidges(value, V), 1e-12);
            assertEquals(Math.max(-1.0, value), NoiseTransforms.tectonicContinentalness(value, V), 1e-12);
        }
        assertEquals(0.0, NoiseTransforms.oceanBias(V));
    }

    @Test
    void transformsAreMonotonicAtTheExtremes() {
        for (WorldgenSetting setting : new WorldgenSetting[] {WorldgenSetting.RIVER_WIDTH, WorldgenSetting.PEAKS,
            WorldgenSetting.BEACH_WIDTH, WorldgenSetting.MOUNTAIN_HEIGHT, WorldgenSetting.OCEAN_DEPTH}) {
            for (double value : new double[] {setting.min(), setting.max()}) {
                GenerationConfig config = V.with(setting, value);
                assertMonotonic(v -> NoiseTransforms.weirdness(v, config), setting + "=" + value);
                assertMonotonic(v -> NoiseTransforms.beachContinentalness(v, config), setting + "=" + value);
                assertMonotonic(v -> NoiseTransforms.offset(v, config), setting + "=" + value);
            }
        }
    }

    @Test
    void moreOceanDoesNotRaiseMushroomIslands() {
        GenerationConfig ocean = V.with(WorldgenSetting.OCEAN_AMOUNT, 3.0);
        assertMonotonic(v -> NoiseTransforms.continentalness(v, ocean), "ocean_amount=3");
        assertEquals(-1.0, NoiseTransforms.continentalness(-0.6, ocean), 1e-12, "deep ocean stays deep ocean");
        assertEquals(-1.1, NoiseTransforms.continentalness(-1.1, ocean), 1e-12, "Minecraft's own mushroom islands stay");
        assertEquals(0.3 - 0.64, NoiseTransforms.continentalness(0.3, ocean), 1e-12);
        GenerationConfig before = ocean.withAlgorithm(GenerationConfig.ALGORITHM_WIRED);
        assertEquals(-1.24, NoiseTransforms.continentalness(-0.6, before), 1e-12, "older worlds keep theirs");
        assertEquals(-1.2, NoiseTransforms.continentalness(-1.2, V), 1e-12);
    }

    @Test
    void wideRiversWidenTheValleyBand() {
        GenerationConfig wide = V.with(WorldgenSetting.RIVER_WIDTH, 3.0);
        // A weirdness that is outside vanilla's river band (|w| < 0.05) falls inside it after widening.
        assertTrue(Math.abs(NoiseTransforms.weirdness(0.12, wide)) < NoiseTransforms.RIVER_BAND);
        assertTrue(NoiseTransforms.weirdness(-0.12, wide) < 0, "keeps the sign used for biome variants");
    }

    @Test
    void mountainHeightOnlyChangesHighTerrainAndStaysBelowTheLimit() {
        GenerationConfig tall = V.with(WorldgenSetting.MOUNTAIN_HEIGHT, 2.0);
        assertEquals(-0.3, NoiseTransforms.offset(-0.3, tall), 1e-12);
        assertTrue(NoiseTransforms.offset(0.5, tall) > 0.5);
        double uncapped = NoiseTransforms.MOUNTAIN_BASE_OFFSET + (0.9 - NoiseTransforms.MOUNTAIN_BASE_OFFSET) * 2.0;
        assertTrue(NoiseTransforms.offset(0.9, tall) < uncapped - 0.5, "soft cap keeps peaks under the build limit");
    }

    @Test
    void oceanDepthOnlyChangesTheSeabed() {
        GenerationConfig deep = V.with(WorldgenSetting.OCEAN_DEPTH, 2.0);
        assertTrue(NoiseTransforms.offset(-0.7, deep) < -0.7);
        assertEquals(-0.4, NoiseTransforms.offset(-0.4, deep), 1e-12);
    }

    @Test
    void tallestMountainsStayBelowTheBuildLimit() {
        GenerationConfig tallest = V.with(WorldgenSetting.MOUNTAIN_HEIGHT, WorldgenSetting.MOUNTAIN_HEIGHT.max());
        for (double offset = -0.2; offset <= 1.0; offset += 0.01) {
            double result = NoiseTransforms.offset(offset, tallest);
            assertTrue(result < NoiseTransforms.OFFSET_SOFT_CAP + NoiseTransforms.OFFSET_HEADROOM, "offset " + offset + " -> " + result);
        }
    }

    private static void assertMonotonic(DoubleUnaryOperator function, String label) {
        double previous = Double.NEGATIVE_INFINITY;
        for (double value = -1.5; value <= 1.5; value += 0.001) {
            double result = function.applyAsDouble(value);
            assertTrue(result >= previous - 1e-12, label + " not monotonic at " + value);
            previous = result;
        }
    }

    @Test
    void tectonicErosionMovesAwayFromItsMountainsWithMoreErosion() {
        GenerationConfig eroded = V.with(WorldgenSetting.EROSION, 1.0);
        GenerationConfig mountainous = V.with(WorldgenSetting.MOUNTAIN_AMOUNT, 2.0);
        for (double value = -0.9; value <= 0.9; value += 0.05) {
            assertTrue(Math.abs(NoiseTransforms.tectonicErosion(value, eroded)) > Math.abs(value));
            assertTrue(Math.abs(NoiseTransforms.tectonicErosion(value, mountainous)) <= Math.abs(value));
            assertTrue(NoiseTransforms.tectonicErosion(value, eroded) * value >= 0, "the sign is kept");
        }
    }
}
