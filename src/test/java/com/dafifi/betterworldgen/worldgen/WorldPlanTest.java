package com.dafifi.betterworldgen.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dafifi.betterworldgen.BuiltInPreset;
import com.dafifi.betterworldgen.GenerationConfig;
import com.dafifi.betterworldgen.WorldgenSetting;
import org.junit.jupiter.api.Test;

class WorldPlanTest {
    private static final long SEED = 12345L;

    private static GenerationConfig area(int continents, double radius) {
        return GenerationConfig.VANILLA.with(WorldgenSetting.WORLD_SHAPE, WorldgenSetting.SHAPE_AREA)
            .with(WorldgenSetting.WORLD_SIZE, 8192).with(WorldgenSetting.CONTINENT_COUNT, continents)
            .with(WorldgenSetting.CONTINENT_RADIUS, radius).with(WorldgenSetting.ISLANDS, 0).with(WorldgenSetting.LAKES, 0);
    }

    /** Counts separate landmasses on a grid (4-connected flood fill), ignoring tiny coastal fragments. */
    private static int landmasses(WorldPlan plan, int half, int step) {
        return landmasses(plan, half, step, 6);
    }

    private static int landmasses(WorldPlan plan, int half, int step, int minimumCells) {
        int n = 2 * half / step + 1;
        boolean[][] land = new boolean[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) land[i][j] = plan.sample(-half + i * step, -half + j * step).land > 0.0;
        }
        boolean[][] seen = new boolean[n][n];
        int count = 0;
        java.util.ArrayDeque<int[]> queue = new java.util.ArrayDeque<>();
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if (!land[i][j] || seen[i][j]) continue;
                int size = 0;
                queue.add(new int[] {i, j});
                seen[i][j] = true;
                while (!queue.isEmpty()) {
                    int[] p = queue.poll();
                    size++;
                    int[][] next = {{p[0] + 1, p[1]}, {p[0] - 1, p[1]}, {p[0], p[1] + 1}, {p[0], p[1] - 1}};
                    for (int[] q : next) {
                        if (q[0] < 0 || q[1] < 0 || q[0] >= n || q[1] >= n || seen[q[0]][q[1]] || !land[q[0]][q[1]]) continue;
                        seen[q[0]][q[1]] = true;
                        queue.add(q);
                    }
                }
                if (size >= minimumCells) count++;
            }
        }
        return count;
    }

    @Test
    void naturalWorldsCanAddPlannedRangesOnMinecraftsLand() {
        GenerationConfig config = GenerationConfig.VANILLA.with(WorldgenSetting.PLANNED_MOUNTAINS, WorldgenSetting.MOUNTAINS_PLANNED);
        assertTrue(config.hasPlannedMountains());
        WorldPlan plan = WorldPlan.of(config, SEED);
        assertTrue(plan != null);
        int ranges = 0;
        int plain = 0;
        for (int x = -9000; x <= 9000; x += 96) {
            for (int z = -9000; z <= 9000; z += 96) {
                WorldPlan.Sample s = plan.sample(x, z);
                double mountain = s.mountain;
                boolean untouched = s.mountain == 0.0 && s.foothill == 0.0 && s.highland == 0.0;
                // Minecraft's oceans stay oceans, even under a range.
                assertEquals(-0.6, plan.continentalness(x, z, -0.6), 1e-9);
                if (mountain > 0.95) {
                    ranges++;
                    assertTrue(plan.continentalness(x, z, 0.2) > 0.5, "a range raises inland terrain");
                    assertTrue(plan.erosion(x, z, 0.4) < -0.8, "a range makes the land mountainous");
                } else if (untouched) {
                    plain++;
                    assertEquals(0.2, plan.continentalness(x, z, 0.2), 1e-9);
                    assertEquals(0.4, plan.erosion(x, z, 0.4), 1e-9);
                }
            }
        }
        assertTrue(ranges > 20, "ranges found: " + ranges);
        assertTrue(plain > ranges, "most of the land stays Minecraft's own");
    }

    @Test
    void plannedMountainsOnlyApplyToNaturalWorlds() {
        GenerationConfig designed = area(4, 1500).with(WorldgenSetting.PLANNED_MOUNTAINS, WorldgenSetting.MOUNTAINS_PLANNED);
        assertTrue(!designed.hasPlannedMountains());
        assertEquals(WorldPlan.of(area(4, 1500), SEED).continentalness(100, 200, 0.1),
            new WorldPlan(designed, SEED).continentalness(100, 200, 0.1), 1e-12);
    }

    @Test
    void classicWorldsHaveNoPlan() {
        assertNull(WorldPlan.of(GenerationConfig.VANILLA, SEED));
        assertNull(WorldPlan.of(BuiltInPreset.ALPINE.config(), SEED));
    }

    @Test
    void theRequestedNumberOfContinentsIsPlaced() {
        for (int continents = 1; continents <= 5; continents++) {
            for (int layout = 0; layout < 3; layout++) {
                GenerationConfig config = area(continents, 800).with(WorldgenSetting.LAYOUT_SEED, layout);
                WorldPlan plan = new WorldPlan(config, SEED);
                assertEquals(continents, plan.lands().size());
                assertEquals(continents, landmasses(plan, 4096, 64), continents + " continents, layout " + layout);
            }
        }
    }

    @Test
    void continentsThatDoNotFitMergeIntoOneLandmass() {
        WorldPlan plan = new WorldPlan(area(6, 3500), SEED);
        assertTrue(landmasses(plan, 4096, 64) <= 2, "six huge continents in 8192 blocks overlap");
    }

    @Test
    void islandMapsAreSurroundedByOcean() {
        GenerationConfig config = area(2, 1200).with(WorldgenSetting.WORLD_SHAPE, WorldgenSetting.SHAPE_ISLAND_MAP);
        WorldPlan plan = new WorldPlan(config, SEED);
        for (int x : new int[] {-20000, 6000, 20000}) {
            assertEquals(WorldPlan.DEEP_OCEAN, plan.continentalness(x, 0, 0.9), 1e-9, "deep ocean beyond the map edge at " + x);
        }
    }

    @Test
    void designedAreasContinueAsVanillaOutside() {
        WorldPlan plan = new WorldPlan(area(2, 1200), SEED);
        assertEquals(0.37, plan.continentalness(30000, 30000, 0.37), 1e-9);
        assertEquals(-0.5, plan.erosion(30000, -30000, -0.5), 1e-9);
    }

    @Test
    void mountainsOnlyAppearOnPlannedRanges() {
        GenerationConfig noRanges = area(2, 1500).with(WorldgenSetting.MOUNTAIN_RANGES, 0);
        GenerationConfig ranges = noRanges.with(WorldgenSetting.MOUNTAIN_RANGES, 3);
        WorldPlan flat = new WorldPlan(noRanges, SEED);
        WorldPlan mountainous = new WorldPlan(ranges, SEED);
        double floor = -0.2225 - 0.3 * noRanges.get(WorldgenSetting.FOOTHILLS);
        double lowestWithout = 1;
        double lowestWith = 1;
        int mountainColumns = 0;
        int landColumns = 0;
        for (int x = -4096; x <= 4096; x += 48) {
            for (int z = -4096; z <= 4096; z += 48) {
                if (flat.sample(x, z).outside > 0.0) continue; // the edge blends into vanilla on purpose
                if (flat.sample(x, z).land > 0.1) lowestWithout = Math.min(lowestWithout, flat.erosion(x, z, -1.0));
                if (mountainous.sample(x, z).land > 0.1) {
                    landColumns++;
                    double erosion = mountainous.erosion(x, z, 0.0);
                    lowestWith = Math.min(lowestWith, erosion);
                    if (erosion < -0.6) mountainColumns++;
                }
            }
        }
        assertTrue(lowestWithout >= floor - 1e-9, "without ranges vanilla never reaches mountain erosion: " + lowestWithout);
        assertTrue(lowestWith < -0.8, "ranges reach deep mountain erosion");
        double share = mountainColumns / (double) landColumns;
        assertTrue(share > 0.02 && share < 0.4, "mountains cover part of the land, not all of it: " + share);
    }

    @Test
    void layoutsAreDeterministicAndRerollable() {
        GenerationConfig config = area(3, 1000);
        WorldPlan a = new WorldPlan(config, SEED);
        WorldPlan b = new WorldPlan(config, SEED);
        WorldPlan rerolled = new WorldPlan(config.with(WorldgenSetting.LAYOUT_SEED, 1), SEED);
        assertEquals(a.lands(), b.lands());
        assertNotEquals(a.lands().get(0).x(), rerolled.lands().get(0).x());
        assertEquals(a.continentalness(123, -456, 0.1), b.continentalness(123, -456, 0.1));
    }

    @Test
    void endlessWorldsKeepPlacingContinents() {
        WorldPlan plan = new WorldPlan(BuiltInPreset.ISLAND_CHAINS.config(), SEED);
        assertTrue(landmasses(plan, 6000, 32, 2) >= 9, "many separate islands across an endless world");
        WorldPlan far = new WorldPlan(BuiltInPreset.ISLAND_CHAINS.config(), SEED);
        double land = 0;
        for (int x = 1_000_000; x < 1_010_000; x += 100) land = Math.max(land, far.sample(x, 1_000_000).land);
        assertTrue(land > 0.0, "land still appears a million blocks away");
    }

    @Test
    void designedConfigsIgnoreTheReplacedSliders() {
        GenerationConfig config = GenerationConfig.VANILLA.with(WorldgenSetting.OCEAN_AMOUNT, 1.8)
            .with(WorldgenSetting.WORLD_SHAPE, WorldgenSetting.SHAPE_ENDLESS);
        assertEquals(1.0, config.oceanAmount());
        assertTrue(config.isDesigned());
        assertTrue(!config.isVanilla());
    }

    @Test
    void extremeLayoutsStayFast() {
        GenerationConfig[] extremes = {
            GenerationConfig.VANILLA.with(WorldgenSetting.WORLD_SHAPE, WorldgenSetting.SHAPE_AREA)
                .with(WorldgenSetting.WORLD_SIZE, 65536).with(WorldgenSetting.CONTINENT_COUNT, 32)
                .with(WorldgenSetting.CONTINENT_RADIUS, 16000).with(WorldgenSetting.ISLANDS, 3).with(WorldgenSetting.LAKES, 3)
                .with(WorldgenSetting.MOUNTAIN_RANGES, 20).with(WorldgenSetting.HIGHLANDS, 3).with(WorldgenSetting.COASTLINE, 2),
            GenerationConfig.VANILLA.with(WorldgenSetting.WORLD_SHAPE, WorldgenSetting.SHAPE_ENDLESS)
                .with(WorldgenSetting.CONTINENT_RADIUS, 16000).with(WorldgenSetting.OCEAN_GAP, 16000)
                .with(WorldgenSetting.ISLANDS, 3).with(WorldgenSetting.LAKES, 3).with(WorldgenSetting.MOUNTAIN_RANGES, 20),
            GenerationConfig.VANILLA.with(WorldgenSetting.WORLD_SHAPE, WorldgenSetting.SHAPE_ENDLESS)
                .with(WorldgenSetting.CONTINENT_RADIUS, 100).with(WorldgenSetting.OCEAN_GAP, 50).with(WorldgenSetting.ISLANDS, 3),
        };
        for (GenerationConfig config : extremes) {
            long start = System.nanoTime();
            WorldPlan plan = new WorldPlan(config, SEED);
            double sum = 0;
            for (int i = 0; i < 20_000; i++) {
                int x = (int) ((i * 7919L) % 60000) - 30000;
                int z = (int) ((i * 104729L) % 60000) - 30000;
                sum += plan.continentalness(x, z, 0.0) + plan.erosion(x, z, 0.0);
            }
            double ms = (System.nanoTime() - start) / 1e6;
            assertTrue(Double.isFinite(sum));
            assertTrue(ms < 3000, "plan building and 20,000 columns took " + ms + " ms for " + config);
        }
    }

    @Test
    void tectonicFollowsThePlanWithoutItsOwnIslands() {
        GenerationConfig config = area(2, 1200).with(WorldgenSetting.WORLD_SHAPE, WorldgenSetting.SHAPE_ISLAND_MAP)
            .with(WorldgenSetting.MOUNTAIN_RANGES, 2);
        WorldPlan plan = new WorldPlan(config, SEED);
        int land = 0;
        for (int x = -6000; x <= 6000; x += 64) {
            for (int z = -6000; z <= 6000; z += 64) {
                double tectonic = 0.3 * Math.sin(x * 0.001) - 0.6;
                double value = plan.tectonicContinentalness(x, z, tectonic);
                assertTrue(value >= -0.5, "below -0.5 Tectonic would raise its own islands: " + value);
                WorldPlan.Sample s = plan.sample(x, z);
                if (s.land > 0.3) {
                    land++;
                    assertTrue(value > -0.11, "planned land is Tectonic land: " + value);
                }
                double erosion = plan.tectonicErosion(x, z, -0.7);
                assertTrue(erosion <= 0, "the sign is kept");
                if (s.mountain > 0.99) assertEquals(0.0, erosion, 0.02, "ranges are where Tectonic builds mountains");
                if (s.land > 0.1 && s.mountain == 0 && s.foothill == 0 && s.highland == 0) {
                    assertTrue(Math.abs(plan.tectonicErosion(x, z, 0.01)) >= 0.2, "no mountains between ranges");
                }
            }
        }
        assertTrue(land > 100);
    }

    @Test
    void tectonicGeneratesNormallyOutsideADesignedArea() {
        WorldPlan plan = new WorldPlan(area(2, 1200), SEED);
        assertEquals(-0.7, plan.tectonicContinentalness(30000, 30000, -0.7), 1e-9);
        assertEquals(0.05, plan.tectonicErosion(30000, 30000, 0.05), 1e-9);
    }

    private static GenerationConfig endless() {
        return GenerationConfig.VANILLA.with(WorldgenSetting.WORLD_SHAPE, WorldgenSetting.SHAPE_ENDLESS);
    }

    /**
     * The biggest cut along a line of columns: a step between two neighbouring columns that is much larger than the steps
     * on both sides of it. Steep slopes spread over several columns; only a feature that ends abruptly makes a cut.
     */
    private static double largestCut(java.util.function.IntToDoubleFunction values, int from, int to) {
        double largest = 0.0;
        double[] v = {values.applyAsDouble(from), values.applyAsDouble(from + 1), values.applyAsDouble(from + 2), 0.0};
        for (int i = from + 3; i <= to; i++) {
            v[3] = values.applyAsDouble(i);
            double step = Math.abs(v[2] - v[1]);
            double around = Math.max(Math.abs(v[1] - v[0]), Math.abs(v[3] - v[2]));
            if (step > 3.0 * around + 0.02) largest = Math.max(largest, step);
            v[0] = v[1];
            v[1] = v[2];
            v[2] = v[3];
        }
        return largest;
    }

    @Test
    void layoutsHaveNoStraightSeams() {
        GenerationConfig[] configs = {
            BuiltInPreset.PANGAEA.config(), BuiltInPreset.CONTINENTS.config(), BuiltInPreset.ISLAND_CHAINS.config(), endless(),
            endless().with(WorldgenSetting.COASTLINE, 2), area(3, 1500),
            GenerationConfig.VANILLA.with(WorldgenSetting.PLANNED_MOUNTAINS, WorldgenSetting.MOUNTAINS_PLANNED),
        };
        for (GenerationConfig config : configs) {
            for (long seed = 1; seed <= 3; seed++) {
                WorldPlan plan = new WorldPlan(config, seed);
                for (int line = -5000; line <= 5000; line += 1009) {
                    int fixed = line;
                    String where = " at line " + line + ", seed " + seed + ", " + config;
                    // The shore itself is a deliberate 0.04 step that follows the coastline.
                    double land = Math.max(largestCut(x -> plan.continentalness(x, fixed, 0.1), -5000, 5000),
                        largestCut(z -> plan.continentalness(fixed, z, 0.1), -5000, 5000));
                    assertTrue(land < 0.08, "continentalness is cut by " + land + where);
                    double erosion = Math.max(largestCut(x -> plan.erosion(x, fixed, 0.1), -5000, 5000),
                        largestCut(z -> plan.erosion(fixed, z, 0.1), -5000, 5000));
                    assertTrue(erosion < 0.08, "erosion is cut by " + erosion + where);
                }
            }
        }
    }

    @Test
    void playersSpawnOnPlannedLand() {
        GenerationConfig[] configs = {
            endless(), endless().with(WorldgenSetting.CONTINENT_RADIUS, 4000).with(WorldgenSetting.OCEAN_GAP, 4000),
            endless().with(WorldgenSetting.CONTINENT_RADIUS, 500).with(WorldgenSetting.OCEAN_GAP, 16000),
            BuiltInPreset.ISLAND_CHAINS.config(), area(1, 1500), area(3, 1000).with(WorldgenSetting.WORLD_SIZE, 65536),
            BuiltInPreset.ISLAND_MAP.config(),
        };
        for (GenerationConfig config : configs) {
            for (long seed = 1; seed <= 40; seed++) {
                WorldPlan plan = new WorldPlan(config, seed);
                double land = -1.0;
                for (int x = -512; x <= 512; x += 64) {
                    for (int z = -512; z <= 512; z += 64) land = Math.max(land, plan.sample(x, z).land);
                }
                assertTrue(land > 0.1, "no planned land within 512 blocks of the origin for seed " + seed + ", " + config);
            }
        }
    }

    /** Fingerprints recorded with mod 1.5.2: worlds created with it must keep generating the same land. */
    @Test
    void worldsFromBeforeTheSeamlessAlgorithmStayTheSame() {
        GenerationConfig rough = endless().with(WorldgenSetting.COASTLINE, 2).with(WorldgenSetting.FOOTHILLS, 2)
            .with(WorldgenSetting.HIGHLANDS, 2).with(WorldgenSetting.LAKES, 2);
        GenerationConfig tiny = endless().with(WorldgenSetting.CONTINENT_RADIUS, 100).with(WorldgenSetting.OCEAN_GAP, 50)
            .with(WorldgenSetting.ISLANDS, 3).with(WorldgenSetting.RANGE_WIDTH, 1000);
        GenerationConfig natural = GenerationConfig.VANILLA.with(WorldgenSetting.PLANNED_MOUNTAINS, 1)
            .with(WorldgenSetting.MOUNTAIN_RANGES, 5);
        assertEquals(0xfe69da3cc0e5e832L, fingerprint(BuiltInPreset.PANGAEA.config()));
        assertEquals(0x8c4dcbf395a4e469L, fingerprint(BuiltInPreset.CONTINENTS.config()));
        assertEquals(0xbccf09d5058e1ac4L, fingerprint(BuiltInPreset.ISLAND_MAP.config()));
        assertEquals(0xcfa78ab37c8b5035L, fingerprint(BuiltInPreset.ISLAND_CHAINS.config()));
        assertEquals(0x499b29b189dea3e0L, fingerprint(natural));
        assertEquals(0x5e63f918caa65348L, fingerprint(rough));
        assertEquals(0x3878927861e6b921L, fingerprint(tiny));
    }

    private static long fingerprint(GenerationConfig config) {
        WorldPlan plan = new WorldPlan(config.withAlgorithm(GenerationConfig.ALGORITHM_WIRED), SEED);
        long hash = 0;
        for (int x = -6000; x <= 6000; x += 61) {
            for (int z = -6000; z <= 6000; z += 61) {
                hash = hash * 31 + Math.round(plan.continentalness(x, z, 0.1) * 1e6);
                hash = hash * 31 + Math.round(plan.erosion(x, z, 0.1) * 1e6);
                hash = hash * 31 + Math.round(plan.tectonicErosion(x, z, 0.1) * 1e6);
            }
        }
        return hash;
    }
}
