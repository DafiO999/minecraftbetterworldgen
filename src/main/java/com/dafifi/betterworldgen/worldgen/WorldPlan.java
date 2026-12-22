package com.dafifi.betterworldgen.worldgen;

import com.dafifi.betterworldgen.GenerationConfig;
import com.dafifi.betterworldgen.WorldgenSetting;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The layout a player designed: continents, islands, lakes, mountain ranges and highlands, placed deterministically from
 * the world seed and the designer options. The plan does not build terrain itself. It answers two questions per column,
 * "how far inland is this?" and "how mountainous should this be?", which replace the large-scale part of vanilla's
 * continentalness and erosion. Vanilla's terrain shaper, caves, rivers, surface rules and biome tables then generate the
 * actual world from those values, so a planned mountain range is real vanilla mountains and the land between ranges
 * stays ordinary plains, forests and hills.
 *
 * <p>Pure Java without Minecraft classes, so it is shared unchanged by every supported version and is unit tested.
 */
public final class WorldPlan {
    /** Continentalness of open deep ocean: inside vanilla's deep-ocean band (-1.05 to -0.455). */
    static final double DEEP_OCEAN = -0.9;
    private static final Map<Key, WorldPlan> CACHE = new ConcurrentHashMap<>();
    private static final ThreadLocal<Sample> LAST_SAMPLE = ThreadLocal.withInitial(Sample::new);

    private final int shape;
    private final double halfSize;
    private final double edgeMargin;
    private final double coastline;
    private final double foothills;
    private final long seed;

    // Designed-area shapes: a fixed feature list with a bucket index for fast lookups.
    private final List<Blob> lands = new ArrayList<>();
    private final List<Blob> lakes = new ArrayList<>();
    private final List<Blob> highlands = new ArrayList<>();
    private final List<Range> ranges = new ArrayList<>();
    private final Index index;

    // Endless shape (and planned mountains on a Natural world): features are generated per cell on demand.
    private final double cellSize;
    private final double cellRadius;
    private final double cellGap;
    private final double islandAmount;
    private final double lakeAmount;
    /** How far cells are shifted, in cells: 0.5 puts the middle of a cell on the world origin, 0 puts a corner there. */
    private final double cellShift;
    private final Map<Long, Cell> cells = new ConcurrentHashMap<>();
    private final GenerationConfig config;
    /** Worlds from mod 1.1.0 to 1.5.2: features end at hard cut-offs. Kept so their new chunks match their old ones. */
    private final boolean hardEdges;

    private record Key(long seed, GenerationConfig config) {}

    record Blob(double x, double z, double radius, long noiseSeed) {}

    record Range(double[] xs, double[] zs, double width, double minX, double minZ, double maxX, double maxZ) {}

    /**
     * One endless-shape cell: its continent with lakes, highlands and ranges, the islands around it, and an index.
     * {@code middleX} and {@code middleZ} are the middle of the cell, not of the continent.
     */
    private record Cell(Index index, double middleX, double middleZ) {}

    // Upper bounds that keep per-column lookups cheap at the extreme ends of the option ranges.
    private static final int MAX_ISLANDS = 1500;
    private static final int MAX_CELL_ISLANDS = 150;
    private static final int MAX_LAKES = 200;
    private static final int MAX_HIGHLANDS = 60;

    /** Land blobs are looked up this many radii from their centre; from {@link #LAND_FADE} on they sink to open ocean. */
    private static final double BLOB_REACH = 1.8;
    private static final double LAND_FADE = 1.4;
    /** Foothills end 3 widths from a range, which {@link #accumulate}'s distance noise stretches to at most 4. */
    private static final double RANGE_REACH = 4.0;
    private static final double RANGE_REACH_HARD = 3.0;
    /** Columns only look at their own and the 8 cells around it, so features fade out before 1.5 cells from the middle. */
    private static final double CELL_FADE = 1.2;
    private static final double CELL_REACH = 1.5;
    /** Farthest the first planned continent's centre lies from the origin, in radii. */
    private static final double SPAWN_CONTINENT_OFFSET = 0.4;

    /** The four planned values at one column. */
    static final class Sample {
        int x = Integer.MIN_VALUE;
        int z = Integer.MIN_VALUE;
        WorldPlan plan;
        /** > 0 on land (1 deep inland), < 0 in water. */
        double land;
        /** 1 on a mountain range's spine, 0 away from ranges. */
        double mountain;
        /** 1 in the hilly belt around ranges, 0 further away. */
        double foothill;
        /** 1 in the middle of a highland, 0 outside. */
        double highland;
        /** 0 inside the designed area, 1 beyond its edge (Designed area and Island map shapes). */
        double outside;
        /** The indexed features near the column and how much each cell's features count there, reused between columns. */
        private final Index.Bucket[] buckets = new Index.Bucket[9];
        private final double[] weights = new double[9];
    }

    /** The plan for a world, or {@code null} when the config does not use the designer. */
    public static WorldPlan of(GenerationConfig config, long worldSeed) {
        if (!config.hasPlan()) return null;
        if (CACHE.size() > 16) CACHE.clear();
        return CACHE.computeIfAbsent(new Key(worldSeed, config), key -> new WorldPlan(key.config(), key.seed()));
    }

    WorldPlan(GenerationConfig config, long worldSeed) {
        this.config = config;
        this.shape = config.worldShape();
        this.hardEdges = config.algorithm() < GenerationConfig.ALGORITHM_SEAMLESS;
        this.cellShift = this.shape == WorldgenSetting.SHAPE_ENDLESS && !this.hardEdges ? 0.5 : 0.0;
        this.seed = mix(worldSeed ^ 0x5DEECE66DL, (long) config.get(WorldgenSetting.LAYOUT_SEED));
        this.halfSize = config.get(WorldgenSetting.WORLD_SIZE) / 2.0;
        this.edgeMargin = Math.max(256.0, this.halfSize * 0.12);
        this.coastline = this.shape == WorldgenSetting.SHAPE_CLASSIC ? WorldgenSetting.COASTLINE.vanilla()
            : config.get(WorldgenSetting.COASTLINE);
        this.foothills = config.get(WorldgenSetting.FOOTHILLS);
        if (this.shape == WorldgenSetting.SHAPE_CLASSIC) {
            // Planned mountains on a Natural world: Minecraft keeps its own land, so ranges and highlands are placed
            // per region of a fixed size, as if each region held one default continent. No islands or lakes.
            this.cellRadius = WorldgenSetting.CONTINENT_RADIUS.vanilla();
            this.cellGap = WorldgenSetting.OCEAN_GAP.vanilla();
            this.islandAmount = 0.0;
            this.lakeAmount = 0.0;
        } else {
            this.cellRadius = config.get(WorldgenSetting.CONTINENT_RADIUS);
            this.cellGap = config.get(WorldgenSetting.OCEAN_GAP);
            this.islandAmount = config.get(WorldgenSetting.ISLANDS);
            this.lakeAmount = config.get(WorldgenSetting.LAKES);
        }
        this.cellSize = 2.0 * this.cellRadius + this.cellGap;
        if (this.shape == WorldgenSetting.SHAPE_ENDLESS || this.shape == WorldgenSetting.SHAPE_CLASSIC) {
            this.index = null;
        } else {
            this.placeDesignedArea(config);
            this.index = new Index(this.lands, this.lakes, this.highlands, this.ranges, this.rangeReach(), Box.EVERYWHERE);
        }
    }

    /** Just above the continentalness below which Tectonic places its own islands. */
    static final double TECTONIC_ISLAND_LIMIT = -0.499;
    /** Natural worlds: planned mountains fade in from Minecraft's coast to slightly inland. */
    static final double NATURAL_COAST = -0.11;
    static final double NATURAL_INLAND = 0.05;
    /** Tectonic erosion magnitude kept between ranges, above the band where Tectonic builds mountains. */
    static final double TECTONIC_FLAT_EROSION = 0.3;
    /** Tectonic erosion magnitude for foothills and highlands: hills, but no peaks. */
    static final double TECTONIC_HILL_EROSION = 0.16;

    public int shape() { return this.shape; }
    public double halfSize() { return this.halfSize; }
    List<Blob> lands() { return this.lands; }
    List<Range> ranges() { return this.ranges; }
    List<Blob> lakes() { return this.lakes; }

    // ------------------------------------------------------------------ the values handed to vanilla generation

    /** Continentalness for a column, replacing vanilla's large-scale shape but keeping a little of its local detail. */
    public double continentalness(int x, int z, double vanilla) {
        Sample s = this.sample(x, z);
        if (this.shape == WorldgenSetting.SHAPE_CLASSIC) {
            // Minecraft's own land and oceans stay; ranges and highlands only rise where Minecraft placed land.
            double onLand = smoothstep(NATURAL_COAST, NATURAL_INLAND, vanilla);
            double value = lerp(vanilla, Math.max(vanilla, 0.55), s.mountain * onLand);
            return value + 0.3 * s.highland * onLand;
        }
        double land = s.land;
        double value;
        if (land >= 0.0) {
            // Interiors stay in vanilla's "mid inland" band (ordinary plains, forests and hills). Vanilla's "far inland"
            // values raise plateaus everywhere, so they are reserved for planned ranges and highlands.
            double inland = 1.0 - Math.pow(1.0 - Math.min(land, 1.0), 2.0);
            value = -0.11 + 0.36 * inland;
            value = lerp(value, Math.max(value, 0.55), s.mountain);
            value += 0.3 * s.highland;
        } else {
            value = -0.15 + 1.4 * land;
        }
        value += 0.08 * vanilla;
        // Oceans stay inside vanilla's deep-ocean band: below -1.05 vanilla places mushroom islands.
        value = Math.max(DEEP_OCEAN, value);
        return switch (this.shape) {
            case WorldgenSetting.SHAPE_AREA -> lerp(value, vanilla, s.outside);
            case WorldgenSetting.SHAPE_ISLAND_MAP -> lerp(value, DEEP_OCEAN, s.outside);
            default -> value;
        };
    }

    /**
     * Erosion for a column. Low erosion is where vanilla raises mountains, so ranges get very low values and the land
     * between them is kept above vanilla's mountain band (how far above depends on the Foothills option).
     */
    public double erosion(int x, int z, double vanilla) {
        Sample s = this.sample(x, z);
        if (this.shape == WorldgenSetting.SHAPE_CLASSIC) {
            // Natural world: Minecraft's own mountains stay, the planned ranges come on top (and their hilly belt).
            double value = lerp(vanilla, Math.min(vanilla, -0.45), s.foothill * this.foothills);
            value = lerp(value, Math.min(value, -0.3), s.highland);
            return lerp(value, -0.85, s.mountain);
        }
        double floor = -0.2225 - 0.3 * this.foothills;
        double value = Math.max(vanilla, floor);
        value = lerp(value, Math.min(value, -0.45), s.foothill * this.foothills);
        value = lerp(value, Math.min(value, -0.3), s.highland);
        value = lerp(value, -0.85, s.mountain);
        return this.shape == WorldgenSetting.SHAPE_AREA ? lerp(value, vanilla, s.outside) : value;
    }

    /**
     * Continentalness for Tectonic's own continentalness ({@code tectonic:noise/raw_continents}), which uses about the
     * same scale as vanilla's. Tectonic raises islands wherever it is below -0.5; the layout has its own islands, so
     * planned oceans stay just above that, except outside a designed area, where Tectonic generates as it normally does.
     */
    public double tectonicContinentalness(int x, int z, double tectonic) {
        if (this.shape == WorldgenSetting.SHAPE_CLASSIC) return this.continentalness(x, z, tectonic);
        double value = Math.max(this.continentalness(x, z, tectonic), TECTONIC_ISLAND_LIMIT);
        if (this.shape == WorldgenSetting.SHAPE_AREA) value = lerp(value, tectonic, this.sample(x, z).outside);
        return value;
    }

    /**
     * Erosion for Tectonic's own erosion noise ({@code tectonic:noise/continent/erosion_raw}). Tectonic raises mountains
     * where that noise is close to zero (it folds the value), the opposite of vanilla's low-erosion mountains, so ranges
     * pull it to zero and the land between them is kept away from zero. The sign, which Tectonic also reads, is kept.
     */
    public double tectonicErosion(int x, int z, double tectonic) {
        Sample s = this.sample(x, z);
        double floor = this.shape == WorldgenSetting.SHAPE_CLASSIC ? 0.0 : Math.max(0.0, TECTONIC_FLAT_EROSION - 0.1 * this.foothills);
        double magnitude = Math.max(Math.abs(tectonic), floor);
        magnitude = lerp(magnitude, Math.min(magnitude, TECTONIC_HILL_EROSION), s.foothill * this.foothills);
        magnitude = lerp(magnitude, Math.min(magnitude, TECTONIC_HILL_EROSION), s.highland);
        magnitude = lerp(magnitude, 0.0, s.mountain);
        double value = Math.copySign(magnitude, tectonic);
        return this.shape == WorldgenSetting.SHAPE_AREA ? lerp(value, tectonic, s.outside) : value;
    }

    Sample sample(int x, int z) {
        Sample s = LAST_SAMPLE.get();
        if (s.x == x && s.z == z && s.plan == this) return s;
        s.x = x;
        s.z = z;
        s.plan = this;
        s.land = -1.0;
        s.mountain = 0.0;
        s.foothill = 0.0;
        s.highland = 0.0;
        s.outside = 0.0;
        if (this.shape == WorldgenSetting.SHAPE_ENDLESS || this.shape == WorldgenSetting.SHAPE_CLASSIC) {
            int cx = (int) Math.floor(x / this.cellSize + this.cellShift);
            int cz = (int) Math.floor(z / this.cellSize + this.cellShift);
            int i = 0;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    Cell cell = this.cell(cx + dx, cz + dz);
                    s.buckets[i] = cell.index.bucket(x, z);
                    s.weights[i] = this.hardEdges ? 1.0 : smoothstep(CELL_REACH * this.cellSize, CELL_FADE * this.cellSize,
                        Math.hypot(x - cell.middleX, z - cell.middleZ));
                    i++;
                }
            }
            this.accumulate(s, x, z, i);
        } else {
            s.buckets[0] = this.index.bucket(x, z);
            s.weights[0] = 1.0;
            this.accumulate(s, x, z, 1);
            double edge = Math.max(Math.abs(x), Math.abs(z)) - this.halfSize;
            s.outside = smoothstep(-this.edgeMargin, this.edgeMargin, edge);
        }
        return s;
    }

    /** Combines the features of the sample's first {@code count} buckets. */
    private void accumulate(Sample s, int x, int z, int count) {
        if (this.hardEdges) {
            for (int i = 0; i < count; i++) if (s.buckets[i] != null) this.accumulateHardEdges(s, x, z, s.buckets[i]);
            return;
        }
        double coast = 1.0;
        if (this.shape != WorldgenSetting.SHAPE_CLASSIC) {
            // All land before any lake or mountain, so the result does not depend on the order of the cells.
            for (int i = 0; i < count; i++) {
                if (s.buckets[i] == null || s.weights[i] <= 0.0) continue;
                for (Blob blob : s.buckets[i].lands) s.land = Math.max(s.land, lerp(-1.0, this.landValue(blob, x, z), s.weights[i]));
            }
            for (int i = 0; i < count; i++) {
                if (s.buckets[i] == null || s.weights[i] <= 0.0) continue;
                for (Blob lake : s.buckets[i].lakes) s.land -= 1.6 * s.weights[i] * Math.max(0.0, this.blobValue(lake, x, z, 0.5));
            }
            if (s.land <= 0.0) return;
            // Mountains and highlands rise from the shore instead of starting as a wall on it.
            coast = smoothstep(0.0, 0.25, s.land);
        }
        // On a Natural world Minecraft places the land, so ranges and highlands are not limited to a planned continent.
        for (int i = 0; i < count; i++) {
            Index.Bucket bucket = s.buckets[i];
            double weight = s.weights[i];
            if (bucket == null || weight <= 0.0) continue;
            for (Blob highland : bucket.highlands) {
                s.highland = Math.max(s.highland, weight * Math.max(0.0, this.blobValue(highland, x, z, 0.7)));
            }
            for (Range range : bucket.ranges) {
                if (isBeyond(range, x, z, range.width * RANGE_REACH)) continue;
                double distance = this.noisyDistance(range, x, z);
                s.mountain = Math.max(s.mountain, weight * smoothstep(range.width, range.width * 0.25, distance));
                s.foothill = Math.max(s.foothill, weight * smoothstep(range.width * 3.0, range.width, distance));
            }
        }
        s.mountain *= coast;
        s.highland *= coast;
        s.foothill *= smoothstep(0.0, 0.1, this.shape == WorldgenSetting.SHAPE_CLASSIC ? 1.0 : s.land);
    }

    /** {@link #accumulate} for one cell as mod 1.1.0 to 1.5.2 did it. Do not change: existing worlds depend on it. */
    private void accumulateHardEdges(Sample s, int x, int z, Index.Bucket bucket) {
        for (Blob blob : bucket.lands) s.land = Math.max(s.land, this.blobValue(blob, x, z, this.coastline));
        for (Blob lake : bucket.lakes) s.land -= 1.6 * Math.max(0.0, this.blobValue(lake, x, z, 0.5));
        for (Blob highland : bucket.highlands) s.highland = Math.max(s.highland, Math.max(0.0, this.blobValue(highland, x, z, 0.7)));
        if (s.land <= 0.0) return;
        for (Range range : bucket.ranges) {
            if (isBeyond(range, x, z, range.width * RANGE_REACH_HARD)) continue;
            double distance = this.noisyDistance(range, x, z);
            s.mountain = Math.max(s.mountain, smoothstep(range.width, range.width * 0.25, distance));
            s.foothill = Math.max(s.foothill, smoothstep(range.width * 3.0, range.width, distance));
        }
        s.mountain *= smoothstep(0.0, 0.25, s.land);
    }

    private double rangeReach() {
        return this.hardEdges ? RANGE_REACH_HARD : RANGE_REACH;
    }

    private static boolean isBeyond(Range range, int x, int z, double reach) {
        return x < range.minX - reach || x > range.maxX + reach || z < range.minZ - reach || z > range.maxZ + reach;
    }

    private double noisyDistance(Range range, int x, int z) {
        return distanceToRange(range, x, z) * (1.0 + 0.25 * fbm(this.seed ^ 0x3C6EF372FE94F82BL, x, z, range.width * 1.5, 2));
    }

    /** {@link #blobValue} for land, sinking to open ocean at the end of the lookup so rough coasts are never cut off straight. */
    private double landValue(Blob blob, int x, int z) {
        double value = this.blobValue(blob, x, z, this.coastline);
        double distance = Math.hypot(x - blob.x, z - blob.z);
        if (distance <= blob.radius * LAND_FADE) return value;
        return lerp(value, -1.0, smoothstep(blob.radius * LAND_FADE, blob.radius * BLOB_REACH, distance));
    }

    /** 1 at a blob's centre, 0 at its (noisy) edge, negative outside. */
    private double blobValue(Blob blob, int x, int z, double raggedness) {
        double r = blob.radius;
        double dx = x - blob.x;
        double dz = z - blob.z;
        double reach = r * BLOB_REACH;
        if (dx > reach || dx < -reach || dz > reach || dz < -reach) return -1.0;
        // Domain warping turns circles into irregular landmasses; the finer noise roughens the coastline.
        double warp = r * (0.25 + 0.2 * raggedness);
        double wx = dx + warp * fbm(blob.noiseSeed, x, z, r * 0.9, 3);
        double wz = dz + warp * fbm(blob.noiseSeed ^ 0x632BE59BD9B4E019L, x, z, r * 0.9, 3);
        double distance = Math.sqrt(wx * wx + wz * wz);
        double rough = 1.0 + raggedness * 0.35 * fbm(blob.noiseSeed ^ 0x9E3779B97F4A7C15L, x, z, Math.max(48.0, r * 0.18), 3);
        return 1.0 - distance / (r * rough);
    }

    private static double distanceToRange(Range range, double x, double z) {
        double best = Double.MAX_VALUE;
        for (int i = 0; i + 1 < range.xs.length; i++) {
            double ax = range.xs[i];
            double az = range.zs[i];
            double bx = range.xs[i + 1];
            double bz = range.zs[i + 1];
            double vx = bx - ax;
            double vz = bz - az;
            double length = vx * vx + vz * vz;
            double t = length == 0.0 ? 0.0 : Math.max(0.0, Math.min(1.0, ((x - ax) * vx + (z - az) * vz) / length));
            double px = ax + t * vx - x;
            double pz = az + t * vz - z;
            best = Math.min(best, px * px + pz * pz);
        }
        return Math.sqrt(best);
    }

    // ------------------------------------------------------------------ placement

    private void placeDesignedArea(GenerationConfig config) {
        Rng rng = new Rng(this.seed);
        double radius = config.get(WorldgenSetting.CONTINENT_RADIUS);
        int count = (int) Math.round(config.get(WorldgenSetting.CONTINENT_COUNT));
        List<Blob> continents = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            double r = radius * rng.range(0.75, 1.25);
            double limit = Math.max(0.0, this.halfSize - r * 0.7);
            double bestX = 0;
            double bestZ = 0;
            double bestScore = -1;
            // Best-candidate sampling spreads continents out; when they cannot fit they overlap and merge.
            for (int attempt = 0; attempt < 40; attempt++) {
                double cx = rng.range(-limit, limit);
                double cz = rng.range(-limit, limit);
                double score = Double.MAX_VALUE;
                for (Blob other : continents) score = Math.min(score, Math.hypot(cx - other.x, cz - other.z) - other.radius - r);
                if (continents.isEmpty()) score = -Math.hypot(cx, cz);
                if (score > bestScore || attempt == 0) {
                    bestScore = score;
                    bestX = cx;
                    bestZ = cz;
                }
            }
            if (continents.isEmpty() && !this.hardEdges) {
                // The first continent covers the origin, where players spawn, however large and empty the area is.
                double distance = Math.hypot(bestX, bestZ);
                double pull = Math.min(1.0, r * SPAWN_CONTINENT_OFFSET / Math.max(1.0, distance));
                bestX *= pull;
                bestZ *= pull;
            }
            Blob continent = new Blob(bestX, bestZ, r, rng.next());
            continents.add(continent);
        }
        this.lands.addAll(continents);
        for (Blob continent : continents) this.decorateContinent(continent, rng, config, this.lakes, this.highlands, this.ranges);

        double areaFactor = Math.pow(this.halfSize * 2.0 / 8192.0, 2.0);
        int islands = Math.min(MAX_ISLANDS, (int) Math.round(config.get(WorldgenSetting.ISLANDS) * 30.0 * areaFactor));
        for (int i = 0; i < islands; i++) {
            double r = rng.range(60.0, 120.0 + radius * 0.15);
            for (int attempt = 0; attempt < 20; attempt++) {
                double ix = rng.range(-this.halfSize + r, this.halfSize - r);
                double iz = rng.range(-this.halfSize + r, this.halfSize - r);
                if (this.continentLand(ix, iz, continents) < -0.15) {
                    this.lands.add(new Blob(ix, iz, r, rng.next()));
                    break;
                }
            }
        }
    }

    private double continentLand(double x, double z, List<Blob> continents) {
        double land = -1.0;
        for (Blob continent : continents) land = Math.max(land, this.blobValue(continent, (int) x, (int) z, this.coastline));
        return land;
    }

    private void decorateContinent(Blob continent, Rng rng, GenerationConfig config, List<Blob> lakes, List<Blob> highlands,
        List<Range> ranges) {
        double r = continent.radius;
        double lakeAmount = this.lakeAmount;
        int lakeCount = Math.min(MAX_LAKES, (int) Math.round(lakeAmount * (1.0 + 5.0 * Math.pow(r / 1500.0, 2.0))));
        for (int i = 0; i < lakeCount; i++) {
            double angle = rng.range(0, Math.PI * 2);
            double distance = r * rng.range(0.1, 0.6);
            lakes.add(new Blob(continent.x + Math.cos(angle) * distance, continent.z + Math.sin(angle) * distance,
                rng.range(40.0, 60.0 + r * 0.08), rng.next()));
        }
        int highlandCount = Math.min(MAX_HIGHLANDS,
            (int) Math.round(config.get(WorldgenSetting.HIGHLANDS) * 3.0 * Math.max(0.5, r / 1500.0)));
        for (int i = 0; i < highlandCount; i++) {
            double angle = rng.range(0, Math.PI * 2);
            double distance = r * rng.range(0.0, 0.55);
            highlands.add(new Blob(continent.x + Math.cos(angle) * distance, continent.z + Math.sin(angle) * distance,
                r * rng.range(0.15, 0.3), rng.next()));
        }
        int rangeCount = (int) Math.round(config.get(WorldgenSetting.MOUNTAIN_RANGES));
        double length = config.get(WorldgenSetting.RANGE_LENGTH);
        double width = config.get(WorldgenSetting.RANGE_WIDTH);
        for (int i = 0; i < rangeCount; i++) {
            double total = Math.min(length * rng.range(0.7, 1.3), r * 1.6);
            int segments = 5;
            double[] xs = new double[segments + 1];
            double[] zs = new double[segments + 1];
            double angle = rng.range(0, Math.PI * 2);
            double startDistance = r * rng.range(0.0, 0.45);
            double startAngle = rng.range(0, Math.PI * 2);
            // Start offset backwards so the range is centred on the chosen point.
            xs[0] = continent.x + Math.cos(startAngle) * startDistance - Math.cos(angle) * total / 2.0;
            zs[0] = continent.z + Math.sin(startAngle) * startDistance - Math.sin(angle) * total / 2.0;
            for (int s = 1; s <= segments; s++) {
                angle += rng.range(-0.45, 0.45);
                xs[s] = xs[s - 1] + Math.cos(angle) * total / segments;
                zs[s] = zs[s - 1] + Math.sin(angle) * total / segments;
                // Bend back toward the middle so ranges stay on their continent.
                double fromCenter = Math.hypot(xs[s] - continent.x, zs[s] - continent.z);
                if (fromCenter > r * 0.8) {
                    double pull = (fromCenter - r * 0.8) / fromCenter;
                    xs[s] -= (xs[s] - continent.x) * pull;
                    zs[s] -= (zs[s] - continent.z) * pull;
                }
            }
            double w = width * rng.range(0.8, 1.2);
            double minX = Double.MAX_VALUE, minZ = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
            for (int s = 0; s <= segments; s++) {
                minX = Math.min(minX, xs[s]);
                maxX = Math.max(maxX, xs[s]);
                minZ = Math.min(minZ, zs[s]);
                maxZ = Math.max(maxZ, zs[s]);
            }
            ranges.add(new Range(xs, zs, w, minX, minZ, maxX, maxZ));
        }
    }

    /** Endless shape: one continent per cell of size (2 × radius + ocean gap), plus islands in the surrounding sea. */
    private Cell cell(int cx, int cz) {
        long key = ((long) cx << 32) ^ (cz & 0xFFFFFFFFL);
        Cell cell = this.cells.get(key);
        if (cell != null) return cell;
        if (this.cells.size() > 4096) this.cells.clear();
        Rng rng = new Rng(mix(mix(this.seed, cx), cz));
        double radius = this.cellRadius;
        double gap = this.cellGap;
        double middleX = (cx + 0.5 - this.cellShift) * this.cellSize;
        double middleZ = (cz + 0.5 - this.cellShift) * this.cellSize;
        // The continent at the origin stays in the middle of its cell, so players always spawn on it.
        double jitter = this.cellShift != 0.0 && cx == 0 && cz == 0 ? 0.0 : gap * 0.4;
        double x = middleX + rng.range(-jitter, jitter);
        double z = middleZ + rng.range(-jitter, jitter);
        List<Blob> lands = new ArrayList<>();
        List<Blob> lakes = new ArrayList<>();
        List<Blob> highlands = new ArrayList<>();
        List<Range> ranges = new ArrayList<>();
        Blob continent = new Blob(x, z, radius * rng.range(0.75, 1.25), rng.next());
        lands.add(continent);
        this.decorateContinent(continent, rng, this.config, lakes, highlands, ranges);
        int islands = Math.min(MAX_CELL_ISLANDS,
            (int) Math.round(this.islandAmount * 6.0 * Math.pow(this.cellSize / 4000.0, 2.0)));
        for (int i = 0; i < islands; i++) {
            double r = rng.range(60.0, 120.0 + radius * 0.15);
            double angle = rng.range(0, Math.PI * 2);
            double distance = continent.radius * 1.35 + r + rng.range(0, Math.max(1.0, gap * 0.5 - r));
            lands.add(new Blob(x + Math.cos(angle) * distance, z + Math.sin(angle) * distance, r, rng.next()));
        }
        // Only columns up to 1.5 cells away look at this cell. Without that limit, wide ranges in tiny cells would fill
        // thousands of buckets per cell.
        double reach = CELL_REACH * this.cellSize;
        Box visible = new Box(middleX - reach, middleZ - reach, middleX + reach, middleZ + reach);
        cell = new Cell(new Index(lands, lakes, highlands, ranges, this.rangeReach(), visible), middleX, middleZ);
        this.cells.put(key, cell);
        return cell;
    }

    // ------------------------------------------------------------------ spatial index for designed areas

    private record Box(double minX, double minZ, double maxX, double maxZ) {
        static final Box EVERYWHERE = new Box(-Double.MAX_VALUE, -Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE);
    }

    private static final class Index {
        private static final double BUCKET = 512.0;
        private final int minX;
        private final int minZ;
        private final int sizeX;
        private final int sizeZ;
        private final Bucket[] buckets;

        static final class Bucket {
            final List<Blob> lands = new ArrayList<>();
            final List<Blob> lakes = new ArrayList<>();
            final List<Blob> highlands = new ArrayList<>();
            final List<Range> ranges = new ArrayList<>();
        }

        /** Buckets covering the features' own bounds inside {@code limit}, so cells far from the origin stay small. */
        Index(List<Blob> lands, List<Blob> lakes, List<Blob> highlands, List<Range> ranges, double rangeReach, Box limit) {
            double x0 = Double.MAX_VALUE, z0 = Double.MAX_VALUE, x1 = -Double.MAX_VALUE, z1 = -Double.MAX_VALUE;
            for (List<Blob> blobs : List.of(lands, lakes, highlands)) {
                for (Blob blob : blobs) {
                    double reach = blob.radius * BLOB_REACH;
                    x0 = Math.min(x0, blob.x - reach);
                    z0 = Math.min(z0, blob.z - reach);
                    x1 = Math.max(x1, blob.x + reach);
                    z1 = Math.max(z1, blob.z + reach);
                }
            }
            for (Range range : ranges) {
                double reach = range.width * rangeReach;
                x0 = Math.min(x0, range.minX - reach);
                z0 = Math.min(z0, range.minZ - reach);
                x1 = Math.max(x1, range.maxX + reach);
                z1 = Math.max(z1, range.maxZ + reach);
            }
            x0 = Math.max(x0, limit.minX);
            z0 = Math.max(z0, limit.minZ);
            x1 = Math.min(x1, limit.maxX);
            z1 = Math.min(z1, limit.maxZ);
            if (x0 > x1 || z0 > z1) {
                x0 = z0 = 0;
                x1 = z1 = 1;
            }
            this.minX = cellOf(x0);
            this.minZ = cellOf(z0);
            this.sizeX = cellOf(x1) - this.minX + 1;
            this.sizeZ = cellOf(z1) - this.minZ + 1;
            this.buckets = new Bucket[this.sizeX * this.sizeZ];
            for (Blob blob : lands) this.add(blob.x, blob.z, blob.radius * BLOB_REACH, bucket -> bucket.lands.add(blob));
            for (Blob blob : lakes) this.add(blob.x, blob.z, blob.radius * BLOB_REACH, bucket -> bucket.lakes.add(blob));
            for (Blob blob : highlands) this.add(blob.x, blob.z, blob.radius * BLOB_REACH, bucket -> bucket.highlands.add(blob));
            for (Range range : ranges) {
                double reach = range.width * rangeReach;
                this.addBox(range.minX - reach, range.minZ - reach, range.maxX + reach, range.maxZ + reach,
                    bucket -> bucket.ranges.add(range));
            }
        }

        private void add(double x, double z, double reach, java.util.function.Consumer<Bucket> action) {
            this.addBox(x - reach, z - reach, x + reach, z + reach, action);
        }

        private void addBox(double x0, double z0, double x1, double z1, java.util.function.Consumer<Bucket> action) {
            int lastX = Math.min(cellOf(x1) - this.minX, this.sizeX - 1);
            int lastZ = Math.min(cellOf(z1) - this.minZ, this.sizeZ - 1);
            for (int ix = Math.max(cellOf(x0) - this.minX, 0); ix <= lastX; ix++) {
                for (int iz = Math.max(cellOf(z0) - this.minZ, 0); iz <= lastZ; iz++) {
                    int i = ix * this.sizeZ + iz;
                    if (this.buckets[i] == null) this.buckets[i] = new Bucket();
                    action.accept(this.buckets[i]);
                }
            }
        }

        private static int cellOf(double coordinate) {
            return (int) Math.floor(coordinate / BUCKET);
        }

        Bucket bucket(int x, int z) {
            int ix = cellOf(x) - this.minX;
            int iz = cellOf(z) - this.minZ;
            if (ix < 0 || iz < 0 || ix >= this.sizeX || iz >= this.sizeZ) return null;
            return this.buckets[ix * this.sizeZ + iz];
        }
    }

    // ------------------------------------------------------------------ deterministic noise and randomness

    private static final class Rng {
        private long state;

        Rng(long seed) {
            this.state = seed;
        }

        long next() {
            this.state += 0x9E3779B97F4A7C15L;
            long z = this.state;
            z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
            z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
            return z ^ (z >>> 31);
        }

        double range(double min, double max) {
            return min + (max - min) * ((this.next() >>> 11) * 0x1.0p-53);
        }
    }

    static long mix(long a, long b) {
        long h = a * 0x9E3779B97F4A7C15L + b;
        h ^= h >>> 32;
        h *= 0xD6E8FEB86659FD93L;
        h ^= h >>> 32;
        return h;
    }

    static double fbm(long seed, double x, double z, double scale, int octaves) {
        double sum = 0.0;
        double amplitude = 1.0;
        double normalization = 0.0;
        for (int octave = 0; octave < octaves; octave++) {
            sum += valueNoise(seed + octave * 0x632BE59BD9B4E019L, x / scale, z / scale) * amplitude;
            normalization += amplitude;
            amplitude *= 0.5;
            scale *= 0.5;
        }
        return sum / normalization;
    }

    private static double valueNoise(long seed, double x, double z) {
        int x0 = (int) Math.floor(x);
        int z0 = (int) Math.floor(z);
        double tx = fade(x - x0);
        double tz = fade(z - z0);
        double a = lerp(hash(seed, x0, z0), hash(seed, x0 + 1, z0), tx);
        double b = lerp(hash(seed, x0, z0 + 1), hash(seed, x0 + 1, z0 + 1), tx);
        return lerp(a, b, tz);
    }

    private static double hash(long seed, int x, int z) {
        long h = seed ^ (long) x * 0x632BE59BD9B4E019L ^ (long) z * 0xC6BC279692B5CC83L;
        h ^= h >>> 27;
        h *= 0x3C79AC492BA7B653L;
        h ^= h >>> 33;
        h *= 0x1C69B3F74AC4AE35L;
        h ^= h >>> 27;
        return ((h >>> 11) * 0x1.0p-53) * 2.0 - 1.0;
    }

    private static double fade(double t) {
        return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
    }

    static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    static double smoothstep(double edge0, double edge1, double value) {
        double t = (value - edge0) / (edge1 - edge0);
        t = Math.max(0.0, Math.min(1.0, t));
        return t * t * (3.0 - 2.0 * t);
    }
}
