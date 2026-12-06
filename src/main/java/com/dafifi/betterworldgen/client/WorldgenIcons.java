package com.dafifi.betterworldgen.client;

import com.dafifi.betterworldgen.WorldgenSetting;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * 16×16 pixel-art icons drawn in code, so they need no textures and no version-specific texture API.
 *
 * <p>Setting icons are tiny scenes of what the current value does to the world: a small, medium or tall mountain for
 * Mountain Height, one or several rivers for River Frequency, and so on. They are opaque tiles. Category and action
 * icons are outlined shapes on a transparent background, for buttons.
 */
final class WorldgenIcons {
    static final int SIZE = 16;

    enum Action { DONE, RESET, RANDOMIZE, PRESETS, BUILT_IN }

    private static final int CLEAR = 0;
    private static final int OUTLINE = 0xFF1B1B1B;
    private static final int SKY = 0xFF9CCBFF;
    private static final int SKY_COLD = 0xFFCADCF0;
    private static final int SKY_HOT = 0xFFF5DCA6;
    private static final int SKY_RAIN = 0xFF9AAABB;
    private static final int GRASS = 0xFF5DA03A;
    private static final int FOREST = 0xFF3B7A2C;
    private static final int JUNGLE = 0xFF2C8A28;
    private static final int DIRT = 0xFF7A5232;
    private static final int STONE = 0xFF8E8E8E;
    private static final int STONE_DARK = 0xFF6A6A6A;
    private static final int SNOW = 0xFFF4F8FF;
    private static final int SAND = 0xFFE3D59A;
    private static final int SAND_DARK = 0xFFC9B46E;
    private static final int SAVANNA = 0xFFB9AE55;
    private static final int WATER = 0xFF3B72D9;
    private static final int WATER_LIGHT = 0xFF6496EC;
    private static final int DEEP = 0xFF22468F;
    private static final int OCEAN = 0xFF2C5DB8;
    private static final int OCEAN_DIM = 0xFF22406E;
    private static final int LAND = 0xFF63A846;
    private static final int LAND_DIM = 0xFF3F6234;
    private static final int TRUNK = 0xFF6B4423;
    private static final int LEAVES = 0xFF3F8F2F;
    private static final int SPRUCE = 0xFF2F5D3A;
    private static final int CACTUS = 0xFF4E9A3A;
    private static final int SUN = 0xFFFFD84A;
    private static final int CLOUD = 0xFFF2F2F2;
    private static final int CLOUD_DARK = 0xFFC9CED6;
    private static final int RAIN = 0xFF3F6FD8;
    private static final int BORDER = 0xFFFFFFFF;

    // Fixed "random" profiles so the icons stay the same from frame to frame.
    private static final double[] ROUGH = {0, 1.5, -0.6, 2.1, 0.4, -1.6, 1.1, 2.2, -0.9, 0.3, 1.8, -1.3, 0.6, 2.0, -0.4, 1.0};
    private static final double[] JAGGED = {3, 6, 9, 6, 4, 8, 10, 7, 4, 7, 9, 5, 3, 5, 8, 4};
    private static final double[] SPIKES = {1, 4, 2, 5, 3, 0, 4, 5, 1, 3, 5, 2, 4, 1, 3, 0};
    private static final int[][] ISLAND_SPOTS = {{2, 2}, {13, 2}, {14, 9}, {3, 13}, {11, 14}, {7, 1}, {1, 7}, {14, 13}, {8, 14}, {13, 6}};
    private static final int[][] LAKE_SPOTS = {{4, 5}, {10, 4}, {7, 8}, {3, 9}, {11, 10}, {7, 12}, {12, 7}, {6, 2}};
    private static final int[][] TREE_SPOTS = {{2, 3}, {12, 2}, {5, 12}, {13, 11}, {9, 6}, {3, 8}};

    private static final Map<Long, int[]> SETTING_CACHE = new HashMap<>();
    private static final Map<WorldgenSetting.Category, int[]> CATEGORY_CACHE = new EnumMap<>(WorldgenSetting.Category.class);
    private static final Map<Action, int[]> ACTION_CACHE = new EnumMap<>(Action.class);
    private static final int[][] SHAPE_CACHE = new int[4][];

    private WorldgenIcons() {}

    /** The scene for a setting at a value; recomputed only when the value changes. */
    static int[] setting(WorldgenSetting setting, double value) {
        long key = setting.ordinal() * 100_000_000L + Math.round(value * 100.0) + 10_000_000L;
        int[] cached = SETTING_CACHE.get(key);
        if (cached != null) return cached;
        if (SETTING_CACHE.size() > 2048) SETTING_CACHE.clear();
        int[] icon = drawSetting(setting, value);
        SETTING_CACHE.put(key, icon);
        return icon;
    }

    /** The scene of one World Shape choice. */
    static int[] shape(int shape) {
        int index = Math.max(0, Math.min(SHAPE_CACHE.length - 1, shape));
        if (SHAPE_CACHE[index] == null) {
            Pix g = new Pix();
            drawShape(g, index);
            SHAPE_CACHE[index] = g.p;
        }
        return SHAPE_CACHE[index];
    }

    static int[] category(WorldgenSetting.Category category) {
        return CATEGORY_CACHE.computeIfAbsent(category, WorldgenIcons::drawCategory);
    }

    static int[] action(Action action) {
        return ACTION_CACHE.computeIfAbsent(action, WorldgenIcons::drawAction);
    }

    private static final Map<int[], int[]> DIMMED_CACHE = new java.util.IdentityHashMap<>();

    /** A greyed-out copy of an icon, for settings that are not used; cached so it stays the same array. */
    static int[] dimmed(int[] icon) {
        int[] cached = DIMMED_CACHE.get(icon);
        if (cached != null) return cached;
        if (DIMMED_CACHE.size() > 256) DIMMED_CACHE.clear();
        int[] dimmed = new int[icon.length];
        for (int i = 0; i < icon.length; i++) {
            int color = icon[i];
            if ((color >>> 24) == 0) continue;
            int r = ((color >> 16) & 0xFF) / 3 + 40;
            int g = ((color >> 8) & 0xFF) / 3 + 40;
            int b = (color & 0xFF) / 3 + 40;
            dimmed[i] = 0xFF000000 | r << 16 | g << 8 | b;
        }
        DIMMED_CACHE.put(icon, dimmed);
        return dimmed;
    }

    /**
     * Where a value sits in its range as 0..1, with the default in the middle, so "less than default" and "more than
     * default" each get half of the icon's range. Block distances are compared on a log scale.
     */
    static double level(WorldgenSetting setting, double value) {
        double min = setting.min();
        double max = setting.max();
        double mid = setting.vanilla();
        if (setting.format() == WorldgenSetting.Format.BLOCKS) {
            min = Math.log(min);
            max = Math.log(max);
            mid = Math.log(mid);
            value = Math.log(Math.max(1.0, value));
        }
        double t;
        if (value <= mid) t = mid - min < 1e-9 ? 0.5 : 0.5 * (value - min) / (mid - min);
        else t = max - mid < 1e-9 ? 0.5 : 0.5 + 0.5 * (value - mid) / (max - mid);
        return Math.max(0.0, Math.min(1.0, t));
    }

    private static int[] drawSetting(WorldgenSetting setting, double value) {
        double t = level(setting, value);
        Pix g = new Pix();
        switch (setting) {
            case WORLD_SHAPE -> drawShape(g, (int) Math.round(value));
            case WORLD_SIZE -> {
                g.fill(OCEAN);
                int half = (int) Math.round(2 + t * 5);
                g.blob(8, 8, half * 0.8, 0.5, 2, LAND);
                g.frame(8 - half - 1, 8 - half - 1, 8 + half, 8 + half, BORDER);
            }
            case CONTINENT_COUNT -> {
                g.fill(OCEAN);
                int count = (int) Math.max(0, Math.min(12, Math.round(value)));
                double radius = count <= 1 ? 5.0 : 5.2 / Math.sqrt(count) + 0.4;
                for (int i = 0; i < count; i++) {
                    double angle = i * 2.39996 + 0.6;
                    double distance = count == 1 ? 0 : 6.0 * Math.sqrt((i + 0.5) / count);
                    g.blob(8 + distance * Math.cos(angle), 8 + distance * Math.sin(angle), radius, radius * 0.18, i, LAND);
                }
            }
            case CONTINENT_RADIUS -> {
                g.fill(OCEAN);
                g.blob(8, 8, 1.3 + t * 6.2, 0.5, 1, LAND);
            }
            case OCEAN_GAP -> {
                g.fill(OCEAN);
                double gap = 1 + t * 10;
                for (int y = 0; y < SIZE; y++) {
                    double center = 8 + 0.8 * Math.sin(y * 0.9);
                    for (int x = 0; x < SIZE; x++) {
                        if (Math.abs(x + 0.5 - center) > gap / 2) g.set(x, y, LAND);
                    }
                }
            }
            case COASTLINE -> {
                g.fill(OCEAN);
                g.blob(8, 8, 5.2, t * 2.6, 3, LAND);
            }
            case ISLANDS -> {
                g.fill(OCEAN);
                g.blob(8, 8, 4.2, 0.6, 2, LAND);
                int count = (int) Math.round(t * ISLAND_SPOTS.length);
                for (int i = 0; i < count; i++) {
                    int[] spot = ISLAND_SPOTS[i];
                    g.set(spot[0], spot[1], LAND);
                    if (i % 3 == 0) g.set(spot[0] + (spot[0] < 8 ? 1 : -1), spot[1], LAND);
                }
            }
            case LAKES -> {
                g.fill(OCEAN);
                g.blob(8, 8, 7.4, 0.5, 5, LAND);
                int count = (int) Math.round(t * LAKE_SPOTS.length);
                for (int i = 0; i < count; i++) {
                    int[] spot = LAKE_SPOTS[i];
                    g.rect(spot[0], spot[1], spot[0] + 2, spot[1] + (i % 2 == 0 ? 2 : 1), WATER);
                }
            }
            case PLANNED_MOUNTAINS -> {
                if (Math.round(value) == WorldgenSetting.MOUNTAINS_PLANNED) {
                    // Long ranges laid across the land, seen from above.
                    g.fill(LAND);
                    ridge(g, 1.5, 6.0, 14.5, 2.5, 0.9);
                    ridge(g, 2.5, 14.0, 13.0, 9.5, 0.9);
                } else {
                    // Minecraft's own mountains: scattered peaks of different heights, side view.
                    double[] h = filled(3);
                    for (int x = 0; x < SIZE; x++) {
                        h[x] = Math.max(h[x], Math.max(peak(x, 3.5, 3.2, 9), Math.max(peak(x, 9.0, 3.6, 12), peak(x, 14.0, 2.6, 7))));
                    }
                    side(g, h, 0, SKY);
                }
            }
            case MOUNTAIN_RANGES -> {
                g.fill(LAND);
                // More than four ridges would merge into one patch at this size.
                int count = (int) Math.max(0, Math.min(4, Math.round(value)));
                if (count == 0) trees(g);
                double spacing = count <= 1 ? 0 : Math.min(5.0, 12.0 / (count - 1));
                for (int i = 0; i < count; i++) {
                    double offset = (i - (count - 1) / 2.0) * spacing;
                    double cx = 8 + offset * 0.5;
                    double cy = 8 + offset * 0.86;
                    ridge(g, cx - 5.2, cy + 3.0, cx + 5.2, cy - 3.0, 0.9);
                }
            }
            case RANGE_LENGTH -> {
                g.fill(LAND);
                trees(g);
                double half = 0.8 + t * 6.6;
                ridge(g, 8 - half * 0.85, 8 + half * 0.5, 8 + half * 0.85, 8 - half * 0.5, 1.0);
            }
            case RANGE_WIDTH -> {
                g.fill(LAND);
                trees(g);
                ridge(g, -1, 8, 17, 8, 0.6 + t * 4.4);
            }
            case HIGHLANDS -> {
                double[] h = filled(4);
                int count = (int) Math.round(t * 3);
                for (int i = 0; i < count; i++) {
                    double center = (i + 0.5) * SIZE / count;
                    for (int x = 0; x < SIZE; x++) {
                        double d = Math.abs(x + 0.5 - center);
                        if (d < 1.9) h[x] = 9;
                        else if (d < 2.9) h[x] = Math.max(h[x], 6.5);
                    }
                }
                side(g, h, 0, SKY);
            }
            case FOOTHILLS -> {
                double[] h = new double[SIZE];
                double amplitude = t * 4.5;
                for (int x = 0; x < SIZE; x++) {
                    double hill = 3 + amplitude * (0.5 + 0.5 * Math.cos((x + 0.5) * 1.25));
                    h[x] = Math.max(hill, peak(x, 8, 4.2, 13));
                }
                side(g, h, 0, SKY);
            }
            case OCEAN_AMOUNT -> {
                g.fill(OCEAN);
                g.blob(8, 8, 8.8 - t * 6.6, 1.1, 4, LAND);
            }
            case CONTINENT_SIZE -> {
                g.fill(OCEAN);
                int cells = 4 - (int) Math.round(t * 3);
                double cell = (double) SIZE / cells;
                for (int cy = 0; cy < cells; cy++) {
                    for (int cx = 0; cx < cells; cx++) {
                        g.blob((cx + 0.5) * cell, (cy + 0.5) * cell, cell * 0.37, cell * 0.06, cx * 3 + cy, LAND);
                    }
                }
            }
            case OCEAN_DEPTH -> {
                g.fill(SKY);
                int surface = 11;
                double depth = 1 + t * 9;
                for (int x = 0; x < SIZE; x++) {
                    double bowl = 1 - Math.pow((x + 0.5 - 8) / 8.0, 2);
                    int floor = (int) Math.max(1, Math.round(surface - depth * bowl));
                    for (int k = 1; k <= SIZE; k++) {
                        int y = SIZE - k;
                        if (k < floor) g.set(x, y, DIRT);
                        else if (k == floor) g.set(x, y, SAND);
                        else if (k <= surface) g.set(x, y, k == surface ? WATER_LIGHT : surface - k >= 4 ? DEEP : WATER);
                    }
                }
            }
            case BEACH_WIDTH -> {
                double width = 0.8 + t * 6;
                for (int y = 0; y < SIZE; y++) {
                    double edge = 4.5 + y * 0.25;
                    for (int x = 0; x < SIZE; x++) {
                        int color = x < edge ? GRASS : x < edge + width ? SAND : (x + y * 2) % 7 == 0 ? WATER_LIGHT : WATER;
                        g.set(x, y, color);
                    }
                }
            }
            case RIVER_FREQUENCY -> {
                g.fill(LAND);
                trees(g);
                int count = 1 + (int) Math.round(t * 3);
                for (int i = 0; i < count; i++) {
                    double base = (i + 0.5) * SIZE / count;
                    for (int y = 0; y < SIZE; y++) g.set((int) Math.floor(base + 1.2 * Math.sin(y * 0.7 + i * 1.7)), y, WATER);
                }
            }
            case RIVER_WIDTH -> {
                g.fill(LAND);
                trees(g);
                double half = 0.5 + t * 3;
                for (int y = 0; y < SIZE; y++) {
                    double center = 8 + 1.6 * Math.sin(y * 0.55);
                    for (int x = 0; x < SIZE; x++) {
                        if (Math.abs(x + 0.5 - center) <= half) g.set(x, y, WATER);
                    }
                }
            }
            case MOUNTAIN_AMOUNT -> {
                double[] h = filled(3);
                int count = (int) Math.round(t * 4);
                for (int i = 0; i < count; i++) {
                    double center = (i + 0.5) * SIZE / count;
                    for (int x = 0; x < SIZE; x++) h[x] = Math.max(h[x], peak(x, center, 3.8, 11 - (i % 2) * 2));
                }
                side(g, h, 0, SKY);
            }
            case MOUNTAIN_HEIGHT -> {
                double[] h = filled(2);
                for (int x = 0; x < SIZE; x++) h[x] = Math.max(h[x], peak(x, 8, 7, 3 + t * 11));
                side(g, h, 0, SKY);
            }
            case MOUNTAIN_SIZE -> {
                double[] h = filled(2);
                for (int x = 0; x < SIZE; x++) h[x] = Math.max(h[x], peak(x, 8, 1.8 + t * 6.4, 6 + t * 7));
                side(g, h, 0, SKY);
            }
            case TERRAIN_ROUGHNESS -> {
                double[] h = new double[SIZE];
                for (int x = 0; x < SIZE; x++) h[x] = 6 + t * 2.4 * ROUGH[x];
                side(g, h, 0, SKY);
            }
            case EROSION -> {
                double[] h = new double[SIZE];
                for (int x = 0; x < SIZE; x++) {
                    double jagged = 4 + JAGGED[x];
                    double flat = 3 + 0.7 * Math.sin(x * 0.8);
                    h[x] = jagged + (flat - jagged) * t;
                }
                side(g, h, t > 0.8 ? 3 : 0, SKY);
            }
            case PEAKS -> {
                double band = 1 + t * 15;
                double[] h = new double[SIZE];
                for (int x = 0; x < SIZE; x++) {
                    h[x] = Math.abs(x + 0.5 - 8) < band / 2 ? 8.5 + SPIKES[x] : 4 + 0.6 * Math.sin(x * 1.3);
                }
                side(g, h, 0, SKY);
            }
            case TEMPERATURE -> temperature(g, t);
            case HUMIDITY -> humidity(g, t);
            case CLIMATE_REGION_SIZE -> {
                int patch = 2 + (int) Math.round(t * 6);
                int[] colors = {SNOW, GRASS, SAND, FOREST, SAVANNA, JUNGLE};
                for (int y = 0; y < SIZE; y++) {
                    for (int x = 0; x < SIZE; x++) {
                        int cx = Math.floorDiv(x + patch / 2, patch);
                        int cy = Math.floorDiv(y + patch / 3, patch);
                        g.set(x, y, colors[Math.floorMod(cx * 2 + cy * 3, colors.length)]);
                    }
                }
            }
            case TECTONIC_TERRAIN -> {
                if (Math.round(value) == WorldgenSetting.MOD_FOLLOWS_LAYOUT) {
                    // The planned map, framed: the mod's land follows the layout.
                    g.fill(OCEAN);
                    g.blob(6.5, 8, 4.6, 1.0, 5, LAND);
                    g.blob(12.5, 4, 1.8, 0.4, 2, LAND);
                    g.line(4, 10, 8, 5.5, 0.8, STONE);
                    g.frame(0, 0, SIZE - 1, SIZE - 1, BORDER);
                } else {
                    // The mod's own rugged terrain in side view.
                    double[] h = new double[SIZE];
                    for (int x = 0; x < SIZE; x++) h[x] = Math.max(Math.max(peak(x, 4.5, 4.5, 13), peak(x, 11.5, 4.5, 10)), 3.5) + JAGGED[x] * 0.15;
                    side(g, h, 4, SKY);
                }
            }
            default -> g.fill(STONE_DARK);
        }
        return g.p;
    }

    private static void drawShape(Pix g, int shape) {
        switch (shape) {
            case WorldgenSetting.SHAPE_ENDLESS -> {
                // Continents repeating in every direction, cut off at the tile's edges.
                g.fill(OCEAN);
                double[][] centers = {{4, 3}, {12, 3}, {0, 9}, {8, 9}, {16, 9}, {4, 15}, {12, 15}};
                for (double[] center : centers) g.blob(center[0], center[1], 2.6, 0.4, (int) center[0], LAND);
            }
            case WorldgenSetting.SHAPE_AREA -> {
                // A designed square around spawn; normal generation (dimmed) continues outside.
                classic(g, LAND_DIM, OCEAN_DIM);
                g.rect(3, 3, 13, 13, OCEAN);
                for (int y = 4; y < 12; y++) {
                    for (int x = 4; x < 12; x++) {
                        if (inBlob(x, y, 8, 8, 3.3, 0.5, 6)) g.set(x, y, LAND);
                    }
                }
                g.frame(3, 3, 12, 12, BORDER);
            }
            case WorldgenSetting.SHAPE_ISLAND_MAP -> {
                // One designed square in endless ocean.
                g.fill(OCEAN);
                g.blob(8, 8, 3.4, 0.8, 7, LAND);
                g.frame(3, 3, 12, 12, BORDER);
            }
            default -> classic(g, LAND, OCEAN);
        }
    }

    /** Vanilla's unplanned mix of land and ocean. */
    private static void classic(Pix g, int land, int ocean) {
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                double n = Math.sin(x * 0.8 + 0.5) + Math.sin(y * 0.65 + 2.0) + 0.8 * Math.sin((x - y) * 0.45 + 1)
                    + 0.6 * Math.sin((x + y) * 0.9);
                g.set(x, y, n > 0.2 ? land : ocean);
            }
        }
    }

    private static void temperature(Pix g, double t) {
        int tier = t < 0.34 ? 0 : t < 0.67 ? 1 : 2;
        g.fill(tier == 0 ? SKY_COLD : tier == 1 ? SKY : SKY_HOT);
        g.rect(0, 12, SIZE, 13, tier == 0 ? SNOW : tier == 1 ? GRASS : SAND);
        g.rect(0, 13, SIZE, SIZE, tier == 2 ? SAND_DARK : DIRT);
        if (tier == 0) {
            spruce(g, 4, 11);
            spruce(g, 11, 11);
            int[][] flakes = {{1, 2}, {8, 1}, {14, 3}, {7, 5}, {1, 8}, {14, 8}};
            int count = (int) Math.round(2 + (0.34 - t) / 0.34 * 4);
            for (int i = 0; i < Math.min(count, flakes.length); i++) g.set(flakes[i][0], flakes[i][1], SNOW);
        } else if (tier == 1) {
            oak(g, 5, 11);
            g.disc(12.5, 3.5, 1.8, SUN);
        } else {
            cactus(g, 5, 11);
            g.disc(11.5, 4, 2.0 + (t - 0.67) / 0.33 * 1.4, SUN);
        }
    }

    private static void humidity(Pix g, double t) {
        int tier = t < 0.34 ? 0 : t < 0.67 ? 1 : 2;
        g.fill(tier == 0 ? SKY_HOT : tier == 1 ? SKY : SKY_RAIN);
        g.rect(0, 12, SIZE, 13, tier == 0 ? SAND : tier == 1 ? GRASS : JUNGLE);
        g.rect(0, 13, SIZE, SIZE, tier == 0 ? SAND_DARK : DIRT);
        if (tier == 0) {
            // A dead bush under a strong sun.
            int[][] bush = {{7, 11}, {7, 10}, {6, 9}, {8, 9}, {5, 8}, {9, 8}, {8, 7}};
            for (int[] p : bush) g.set(p[0], p[1], TRUNK);
            g.disc(12, 3.5, 2.4, SUN);
        } else {
            oak(g, tier == 1 ? 5 : 4, 11);
            if (tier == 2) oak(g, 11, 11);
            cloud(g, tier == 1 ? 9 : 2, 1, tier == 1 ? 6 : 12, tier == 1 ? CLOUD : CLOUD_DARK);
            if (tier == 2) {
                int drops = (int) Math.round(3 + (t - 0.67) / 0.33 * 4);
                int[][] rain = {{4, 5}, {9, 4}, {13, 5}, {6, 7}, {11, 7}, {2, 8}, {8, 9}};
                for (int i = 0; i < Math.min(drops, rain.length); i++) {
                    g.set(rain[i][0], rain[i][1], RAIN);
                    g.set(rain[i][0], rain[i][1] + 1, RAIN);
                }
            }
        }
    }

    private static void spruce(Pix g, int x, int base) {
        g.set(x, base, TRUNK);
        g.rect(x - 2, base - 1, x + 3, base, SPRUCE);
        g.rect(x - 1, base - 2, x + 2, base - 1, SPRUCE);
        g.rect(x - 2, base - 3, x + 3, base - 2, SPRUCE);
        g.rect(x - 1, base - 4, x + 2, base - 3, SPRUCE);
        g.set(x, base - 5, SNOW);
        g.set(x - 2, base - 3, SNOW);
        g.set(x + 2, base - 1, SNOW);
        g.set(x - 1, base - 4, SNOW);
    }

    private static void oak(Pix g, int x, int base) {
        g.rect(x, base - 2, x + 1, base + 1, TRUNK);
        g.disc(x + 0.5, base - 4.2, 2.6, LEAVES);
        g.set(x - 1, base - 5, GRASS);
    }

    private static void cactus(Pix g, int x, int base) {
        g.rect(x, base - 5, x + 1, base + 1, CACTUS);
        g.rect(x - 2, base - 3, x - 1, base - 1, CACTUS);
        g.set(x - 1, base - 2, CACTUS);
        g.rect(x + 2, base - 5, x + 3, base - 3, CACTUS);
        g.set(x + 1, base - 3, CACTUS);
    }

    private static void cloud(Pix g, int x, int y, int width, int color) {
        g.rect(x, y + 1, x + width, y + 3, color);
        g.rect(x + 1, y, x + width / 2 + 1, y + 1, color);
    }

    private static void trees(Pix g) {
        for (int[] spot : TREE_SPOTS) g.set(spot[0], spot[1], FOREST);
    }

    /** A mountain range seen from above: rock with a snowy crest line. */
    private static void ridge(Pix g, double x0, double y0, double x1, double y1, double radius) {
        g.line(x0, y0, x1, y1, radius + 0.45, STONE_DARK);
        g.line(x0, y0, x1, y1, Math.max(0.5, radius - 0.2), STONE);
        g.plot(x0, y0, x1, y1, SNOW);
    }

    private static double peak(int x, double center, double halfWidth, double height) {
        return height * Math.max(0.0, 1.0 - Math.abs(x + 0.5 - center) / halfWidth);
    }

    private static double[] filled(double height) {
        double[] h = new double[SIZE];
        Arrays.fill(h, height);
        return h;
    }

    /** Side view: ground columns rising from the bottom (grass, then rock and snow up high) and water up to {@code water}. */
    private static void side(Pix g, double[] heights, int water, int sky) {
        g.fill(sky);
        for (int x = 0; x < SIZE; x++) {
            int height = (int) Math.max(0, Math.min(SIZE, Math.round(heights[x])));
            boolean shaded = x + 1 < SIZE && heights[x + 1] < heights[x] - 0.3;
            for (int k = 1; k <= height; k++) {
                int color;
                if (height >= 12 && k >= height - 1) color = SNOW;
                else if (k == height) color = height < water ? SAND : height >= 10 ? (shaded ? STONE_DARK : STONE) : GRASS;
                else if (k > 6 && height >= 10) color = shaded ? STONE_DARK : STONE;
                else color = DIRT;
                g.set(x, SIZE - k, color);
            }
            for (int k = height + 1; k <= water; k++) g.set(x, SIZE - k, k == water ? WATER_LIGHT : WATER);
        }
    }

    private static int[] drawCategory(WorldgenSetting.Category category) {
        Pix g = new Pix();
        g.clear();
        switch (category) {
            case LAYOUT -> {
                for (int y = 2; y < 14; y++) {
                    for (int x = 2; x < 14; x++) g.set(x, y, inBlob(x, y, 7, 8, 3.8, 0.9, 3) ? LAND : OCEAN);
                }
                g.set(11, 4, LAND);
                g.set(12, 4, LAND);
                g.set(11, 11, LAND);
            }
            case MOUNTAINS -> {
                for (int x = 1; x < 15; x++) {
                    double h = Math.max(peak(x, 6.5, 5.6, 11), peak(x, 11.5, 3.8, 7));
                    int height = (int) Math.round(h);
                    boolean shaded = peak(x + 1, 6.5, 5.6, 11) < peak(x, 6.5, 5.6, 11) && h > 7;
                    for (int k = 1; k <= height; k++) {
                        int color = height >= 9 && k >= height - 2 ? SNOW : shaded ? STONE_DARK : STONE;
                        g.set(x, 15 - k, color);
                    }
                }
            }
            case LAND_WATER -> {
                for (int y = 3; y < 10; y++) {
                    for (int x = 1; x < 12; x++) {
                        if (inBlob(x, y, 6, 10, 5, 0, 0)) g.set(x, y, y == 9 ? SAND : GRASS);
                    }
                }
                g.rect(1, 10, 15, 14, WATER);
                for (int x = 1; x < 15; x += 3) g.set(x, 10, WATER_LIGHT);
                for (int x = 2; x < 15; x += 4) g.set(x, 12, WATER_LIGHT);
            }
            case TERRAIN -> {
                for (int x = 1; x < 15; x++) {
                    int height = (int) Math.round(5 + 3 * Math.sin(x * 0.55 + 0.2));
                    for (int k = 1; k <= height; k++) g.set(x, 14 - k + 1, k == height ? GRASS : DIRT);
                }
            }
            case CLIMATE -> {
                g.disc(6, 6, 3.4, SUN);
                int[][] rays = {{6, 1}, {1, 6}, {10, 2}, {2, 10}, {11, 6}, {6, 11}, {2, 2}};
                for (int[] ray : rays) g.set(ray[0], ray[1], SUN);
                g.rect(7, 10, 14, 13, CLOUD);
                g.rect(8, 9, 12, 10, CLOUD);
                g.rect(9, 8, 11, 9, CLOUD);
            }
            case OTHER_MODS -> {
                // A puzzle piece: other mods fitting together with this one.
                g.rect(2, 4, 12, 14, LAND);
                g.disc(7, 3, 2.1, LAND);
                g.disc(13, 9, 2.1, LAND);
                g.rect(5, 7, 9, 11, GRASS);
            }
        }
        g.outline(OUTLINE);
        return g.p;
    }

    private static int[] drawAction(Action action) {
        Pix g = new Pix();
        g.clear();
        switch (action) {
            case DONE -> g.art(new String[] {
                "................",
                "................",
                "................",
                "............GG..",
                "...........GGG..",
                "..........GGG...",
                ".........GGG....",
                "..GG....GGG.....",
                "..GGG..GGG......",
                "...GGGGGG.......",
                "....GGGG........",
                ".....GG.........",
            }, "G", 0xFF5BD35B);
            case RESET -> g.art(new String[] {
                "................",
                "................",
                "......WWWW......",
                "....WWWWWW.WW...",
                "...WWW....WWW...",
                "...WW....WWWW...",
                "..WW............",
                "..WW............",
                "..WW........WW..",
                "..WW........WW..",
                "...WW......WW...",
                "...WWW....WWW...",
                "....WWWWWWWW....",
                "......WWWW......",
            }, "W", 0xFFE8E8E8);
            case RANDOMIZE -> {
                g.rect(2, 2, 14, 14, 0xFFF4F4F4);
                g.rect(2, 13, 14, 14, 0xFFC4C4C4);
                g.rect(13, 2, 14, 14, 0xFFC4C4C4);
                int[][] pips = {{4, 4}, {10, 4}, {7, 7}, {4, 10}, {10, 10}};
                for (int[] pip : pips) g.rect(pip[0], pip[1], pip[0] + 2, pip[1] + 2, 0xFF2A2A2A);
            }
            case PRESETS -> g.art(new String[] {
                "................",
                "................",
                "...DBBBBBBBBB...",
                "...DBBBBBBBBBP..",
                "...DBYYYYYYBBP..",
                "...DBBBBBBBBBP..",
                "...DBBBBBBBBBP..",
                "...DBBBBBBBBBP..",
                "...DBBBBBBBBBP..",
                "...DBBBBBBBBBP..",
                "...DBBBBBBBBBP..",
                "...DBBBBBBBBBP..",
                "...DBBBBBBBBBP..",
                "....PPPPPPPPPP..",
            }, "DBYP", 0xFF5C3A1A, 0xFF8B5A2B, 0xFFE8C14A, 0xFFF0E6C8);
            case BUILT_IN -> g.art(new String[] {
                "................",
                ".......YY.......",
                ".......YY.......",
                "......YYYY......",
                "......YYYY......",
                ".YYYYYYYYYYYYYY.",
                "..YYYYYYYYYYYY..",
                "...YYYYYYYYYY...",
                "....YYYYYYYY....",
                "....YYYOOYYY....",
                "...YYYYOOYYYY...",
                "...YYYY..YYYY...",
                "..YYY......YYY..",
                "..YY........YY..",
            }, "YO", 0xFFFFD23A, 0xFFE0A020);
        }
        g.outline(OUTLINE);
        return g.p;
    }

    static boolean inBlob(int x, int y, double cx, double cy, double radius, double rough, int seed) {
        double dx = x + 0.5 - cx;
        double dy = y + 0.5 - cy;
        double angle = Math.atan2(dy, dx);
        double edge = radius + rough * (0.6 * Math.sin(5 * angle + seed) + 0.4 * Math.sin(9 * angle + seed * 2.3 + 1));
        return dx * dx + dy * dy <= edge * edge;
    }

    /** A 16×16 ARGB pixel buffer; 0 is transparent. */
    private static final class Pix {
        final int[] p = new int[SIZE * SIZE];

        void fill(int color) {
            Arrays.fill(this.p, color);
        }

        void clear() {
            this.fill(CLEAR);
        }

        void set(int x, int y, int color) {
            if (x >= 0 && x < SIZE && y >= 0 && y < SIZE) this.p[y * SIZE + x] = color;
        }

        int get(int x, int y) {
            return x >= 0 && x < SIZE && y >= 0 && y < SIZE ? this.p[y * SIZE + x] : CLEAR;
        }

        /** Fills x0 <= x < x1, y0 <= y < y1. */
        void rect(int x0, int y0, int x1, int y1, int color) {
            for (int y = y0; y < y1; y++) {
                for (int x = x0; x < x1; x++) this.set(x, y, color);
            }
        }

        /** A one-pixel outline of the rectangle with inclusive corners. */
        void frame(int x0, int y0, int x1, int y1, int color) {
            this.rect(x0, y0, x1 + 1, y0 + 1, color);
            this.rect(x0, y1, x1 + 1, y1 + 1, color);
            this.rect(x0, y0, x0 + 1, y1 + 1, color);
            this.rect(x1, y0, x1 + 1, y1 + 1, color);
        }

        void disc(double cx, double cy, double radius, int color) {
            this.blob(cx, cy, radius, 0, 0, color);
        }

        /** A roughly round landmass; {@code rough} is how far the coast wanders from the circle. */
        void blob(double cx, double cy, double radius, double rough, int seed, int color) {
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    if (inBlob(x, y, cx, cy, radius, rough, seed)) this.set(x, y, color);
                }
            }
        }

        /** A thick line: every pixel whose center is within {@code radius} of the segment. */
        void line(double x0, double y0, double x1, double y1, double radius, int color) {
            double dx = x1 - x0;
            double dy = y1 - y0;
            double lengthSquared = Math.max(1e-9, dx * dx + dy * dy);
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    double px = x + 0.5 - x0;
                    double py = y + 0.5 - y0;
                    double along = Math.max(0, Math.min(1, (px * dx + py * dy) / lengthSquared));
                    double ex = px - along * dx;
                    double ey = py - along * dy;
                    if (ex * ex + ey * ey <= radius * radius) this.set(x, y, color);
                }
            }
        }

        /** A one-pixel line. */
        void plot(double x0, double y0, double x1, double y1, int color) {
            int steps = (int) Math.ceil(Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0))) + 1;
            for (int i = 0; i <= steps; i++) {
                double f = (double) i / steps;
                this.set((int) Math.floor(x0 + (x1 - x0) * f), (int) Math.floor(y0 + (y1 - y0) * f), color);
            }
        }

        /** Draws rows of characters: each character of {@code keys} maps to the color at the same index. */
        void art(String[] rows, String keys, int... colors) {
            for (int y = 0; y < rows.length; y++) {
                for (int x = 0; x < rows[y].length(); x++) {
                    int index = keys.indexOf(rows[y].charAt(x));
                    if (index >= 0) this.set(x, y, colors[index]);
                }
            }
        }

        /** Surrounds every opaque shape with a one-pixel dark edge so it reads on any button. */
        void outline(int color) {
            int[] source = this.p.clone();
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    if (source[y * SIZE + x] != CLEAR) continue;
                    if (opaque(source, x - 1, y) || opaque(source, x + 1, y) || opaque(source, x, y - 1) || opaque(source, x, y + 1)) {
                        this.set(x, y, color);
                    }
                }
            }
        }

        private static boolean opaque(int[] pixels, int x, int y) {
            return x >= 0 && x < SIZE && y >= 0 && y < SIZE && pixels[y * SIZE + x] != CLEAR;
        }
    }
}
