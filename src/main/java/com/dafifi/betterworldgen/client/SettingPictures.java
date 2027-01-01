package com.dafifi.betterworldgen.client;

import com.dafifi.betterworldgen.WorldgenSetting;
import com.dafifi.betterworldgen.client.Diorama.Plant;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * The pictures on the setting cards: little pieces of land that show what the setting does at its current value, such as
 * low or towering mountains for Mountain Height and one or many rivers for River Frequency.
 */
final class SettingPictures {
    static final int WIDTH = 96;
    static final int HEIGHT = 80;
    private static final int BLOCKS = 22;
    /** Pictures between the lowest and the highest value of a setting; close values share one. */
    private static final int STEPS = 48;
    private static final int SEA = Diorama.SEA;
    private static final int LAND = SEA + 4;
    private static final int FLOOR = 3;

    private static final int JUNGLE_GRASS = 0x4FAE2F;
    private static final int DRY_GRASS = 0xC0B15A;
    private static final int COLD_GRASS = 0x86B08A;
    private static final int RED_SAND = 0xC9713F;

    private static final double[][] ISLANDS = {{2.2, 3}, {13.6, 2.4}, {14, 9.5}, {3, 13.4}, {11, 14.2}, {7.6, 1.6}, {1.6, 8}, {14.4, 13.4}, {7, 14.4}, {13.4, 6}};
    private static final double[][] LAKES = {{4.6, 6}, {10.6, 4.6}, {8, 9.4}, {12, 9.6}, {5, 11.4}, {9.4, 13}, {7.4, 3}, {13.2, 6.4}};

    private static final Map<Integer, int[]> CACHE = new HashMap<>();
    private static final Map<int[], int[]> FADED = new IdentityHashMap<>();

    private SettingPictures() {}

    /** The picture for a setting at a value. The same array as long as the picture does not change. */
    static int[] of(WorldgenSetting setting, double value) {
        boolean whole = setting.format() == WorldgenSetting.Format.CHOICE || setting.format() == WorldgenSetting.Format.COUNT;
        int step = whole ? (int) Math.round(value) : (int) Math.round(level(setting, value) * STEPS);
        return CACHE.computeIfAbsent(setting.ordinal() * 1000 + step, key -> draw(setting, whole ? value : step / (double) STEPS));
    }

    /** A greyed-out copy of a picture, for settings that do nothing at the moment. */
    static int[] faded(int[] picture) {
        return FADED.computeIfAbsent(picture, SettingPictures::fade);
    }

    private static int[] fade(int[] picture) {
        int[] faded = new int[picture.length];
        for (int i = 0; i < picture.length; i++) {
            int color = picture[i];
            int grey = (((color >> 16) & 0xFF) * 3 + ((color >> 8) & 0xFF) * 5 + (color & 0xFF) * 2) / 10;
            faded[i] = 0xFF000000 | Diorama.mix(grey * 0x010101, 0x202833, 0.55);
        }
        return faded;
    }

    /**
     * Where a value sits in its range as 0 to 1, with the default in the middle, so "less than default" and "more than
     * default" each get half of the picture's range. Block distances are compared on a log scale.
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

    /** {@code t} is the value itself for choices and counts, and the {@link #level} otherwise. */
    private static int[] draw(WorldgenSetting setting, double t) {
        return switch (setting) {
            case WORLD_SHAPE -> shape((int) t);
            case WORLD_SIZE -> {
                double half = 2.6 + t * 4.9;
                yield islands((x, z) -> coast(x, z, 8, 8, half * 0.72, 0.6, 2))
                    .mark((x, z) -> onSquare(x, z, half)).fade((x, z) -> outside(x, z, half)).forest(Plant.OAK, 0.12).draw();
            }
            case CONTINENT_COUNT -> continents((int) t);
            case CONTINENT_RADIUS -> islands((x, z) -> coast(x, z, 8, 8, 1.6 + t * 6.2, 0.6, 1)).forest(Plant.OAK, 0.14).draw();
            case OCEAN_GAP -> {
                double gap = 1.2 + t * 9.5;
                yield islands((x, z) -> Math.abs(x - z + 1.2 * Math.sin((x + z) * 0.45)) * 0.8 - gap / 2).forest(Plant.OAK, 0.14).draw();
            }
            case COASTLINE -> islands((x, z) -> coast(x, z, 8, 8, 5.4, t * 2.9, 3)).forest(Plant.OAK, 0.11).draw();
            case ISLANDS -> {
                int count = (int) Math.round(t * ISLANDS.length);
                yield islands((x, z) -> {
                    double land = coast(x, z, 8, 8, 4.2, 0.7, 2);
                    for (int i = 0; i < count; i++) land = Math.max(land, coast(x, z, ISLANDS[i][0], ISLANDS[i][1], 1.25 + i % 3 * 0.25, 0.2, i));
                    return land;
                }).forest(Plant.OAK, 0.14).draw();
            }
            case LAKES -> {
                int count = (int) Math.round(t * LAKES.length);
                yield islands((x, z) -> {
                    double land = coast(x, z, 8, 8, 7.4, 0.5, 5);
                    for (int i = 0; i < count; i++) land = Math.min(land, -coast(x, z, LAKES[i][0], LAKES[i][1], 1.2 + i % 2 * 0.4, 0.2, i));
                    return land;
                }).forest(Plant.OAK, 0.11).draw();
            }
            case PLANNED_MOUNTAINS -> Math.round(t) == WorldgenSetting.MOUNTAINS_PLANNED
                ? scene().land((x, z) -> Math.max(ridge(x, z, 2, 5, 12, 2, 1.9, 24), ridge(x, z, 3, 13, 14, 9, 1.9, 24))).forest(Plant.OAK, 0.17).draw()
                : scene().land((x, z) -> max(hills(x, z), peak(x, z, 3.5, 5, 3.2, 20), peak(x, z, 9.5, 3, 3.6, 27), peak(x, z, 12.5, 11, 3, 16))).forest(Plant.OAK, 0.17).draw();
            case MOUNTAIN_RANGES -> {
                // More than five ridges would merge into one at this size.
                int count = Math.max(0, Math.min(5, (int) t));
                yield scene().land((x, z) -> {
                    double height = hills(x, z);
                    for (int i = 0; i < count; i++) {
                        double middle = 8 + (i - (count - 1) / 2.0) * (count <= 1 ? 0 : Math.min(5.5, 13.0 / (count - 1)));
                        height = Math.max(height, ridge(x, z, middle - 1.5, 2.5, middle + 1.5, 13.5, 1.5, 22 - count));
                    }
                    return height;
                }).forest(Plant.OAK, 0.19).draw();
            }
            case RANGE_LENGTH -> {
                double half = 0.6 + t * 6.9;
                yield scene().land((x, z) -> ridge(x, z, 8 - half, 8 + half * 0.25, 8 + half, 8 - half * 0.25, 2.2, 24)).forest(Plant.OAK, 0.19).draw();
            }
            case RANGE_WIDTH -> scene().land((x, z) -> ridge(x, z, 0, 8.5, 16, 7.5, 1.2 + t * 5.4, 24)).forest(Plant.OAK, 0.19).draw();
            case HIGHLANDS -> {
                int count = (int) Math.round(t * 4);
                double[][] spots = {{8, 5, 3.4}, {3.6, 11, 2.8}, {12.6, 11.4, 3}, {2.6, 3, 2.2}};
                yield scene().land((x, z) -> {
                    double height = hills(x, z);
                    for (int i = 0; i < count; i++) height = Math.max(height, LAND + plateau(coast(x, z, spots[i][0], spots[i][1], spots[i][2], 0.3, i)) * 15);
                    return height;
                }).surface((x, z, height) -> height > 24 ? Diorama.GRASS : height > 19 ? Diorama.STONE : -1).forest(Plant.OAK, 0.11).draw();
            }
            case FOOTHILLS -> scene().land((x, z) -> {
                double away = Math.hypot(x - 7, z - 7);
                double hill = SEA + 2 + t * 15 * Math.max(0, 1 - Math.max(0, away - 4) / 7) * (0.7 + 0.6 * Diorama.noise(x * 0.5, z * 0.5, 4));
                return Math.max(hill, peak(x, z, 7, 7, 3.6, 28));
            }).surface((x, z, height) -> height < 27 && Math.hypot(x - 7, z - 7) > 3 ? Diorama.GRASS : -1).forest(Plant.OAK, 0.17).draw();

            case OCEAN_AMOUNT -> islands((x, z) -> 1.1 - t * 2.7 + Diorama.noise(x * 0.3 + 3, z * 0.3 + 1, 21) * 2.2 + Diorama.noise(x * 0.8, z * 0.8, 22) * 0.5 + 0.6)
                .forest(Plant.OAK, 0.14).draw();
            case CONTINENT_SIZE -> {
                double scale = 0.75 - t * 0.62;
                yield islands((x, z) -> Diorama.noise((x - 8) * scale + 30.6, (z - 8) * scale + 11.6, 25) * 2.4 / Math.max(0.3, scale * 2) + 0.2).forest(Plant.OAK, 0.14).draw();
            }
            case OCEAN_DEPTH -> oceanDepth(t);
            case BEACH_WIDTH -> {
                double width = 0.8 + t * 6.4;
                yield scene().land((x, z) -> {
                    double inland = 9.5 - x + Math.sin(z * 0.6) * 0.8;
                    if (inland < 0) return Math.max(FLOOR, SEA - 1 + inland * 1.6);
                    return inland < width ? SEA : LAND + Math.min(4, (inland - width) * 0.9);
                }).forest(Plant.OAK, 0.17).draw();
            }
            case RIVER_FREQUENCY -> {
                int count = 1 + (int) Math.round(t * 3);
                yield rivers(count, 1.05 - count * 0.06);
            }
            case RIVER_WIDTH -> rivers(1, 0.5 + t * 3.6);
            case MOUNTAIN_AMOUNT -> {
                int count = (int) Math.round(t * 7);
                double[][] spots = {{8, 7, 25}, {3, 3.6, 22}, {13, 3.4, 24}, {3.4, 11.6, 18}, {12.6, 11.8, 17}, {8, 2, 22}, {8, 13, 14}};
                yield scene().land((x, z) -> {
                    double height = hills(x, z);
                    for (int i = 0; i < count; i++) height = Math.max(height, peak(x, z, spots[i][0], spots[i][1], 3.1, spots[i][2]));
                    return height;
                }).forest(Plant.OAK, 0.19).draw();
            }
            case MOUNTAIN_HEIGHT -> scene().land((x, z) -> Math.max(hills(x, z), peak(x, z, 7.5, 7.5, 6.2, 8 + t * 31))).forest(Plant.OAK, 0.17).draw();
            case MOUNTAIN_SIZE -> scene().land((x, z) -> Math.max(hills(x, z), peak(x, z, 7.5, 7.5, 1.8 + t * 8, 13 + t * 17))).forest(Plant.OAK, 0.19).draw();
            case TERRAIN_ROUGHNESS -> scene().land((x, z) -> LAND + 4 + 1.5 * Diorama.noise(x * 0.3, z * 0.3, 31)
                + t * t * 13 * Diorama.noise(x * 1.15, z * 1.15, 32)).forest(Plant.OAK, 0.14).draw();
            case EROSION -> scene().land((x, z) -> {
                double rugged = 20 + 13 * Diorama.noise(x * 0.38 + 5, z * 0.38, 41) + 5 * Diorama.noise(x * 0.9, z * 0.9, 42);
                double flat = LAND + 0.8 * Diorama.noise(x * 0.3, z * 0.3, 43);
                return rugged + (flat - rugged) * Math.pow(t, 0.75);
            }).forest(Plant.OAK, 0.17).draw();
            case PEAKS -> scene().land((x, z) -> {
                double inside = (1.2 + t * 8.5) - Math.hypot(x - 8, z - 8);
                if (inside <= 0) return hills(x, z);
                return LAND + Math.min(1, inside / 1.6) * (13 + 9 * Diorama.noise(x * 0.95, z * 0.95, 52));
            }).forest(Plant.OAK, 0.17).draw();
            case TEMPERATURE -> temperature(t);
            case HUMIDITY -> humidity(t);
            case CLIMATE_REGION_SIZE -> regions(1.8 + t * t * 15);
            case TECTONIC_TERRAIN -> Math.round(t) == WorldgenSetting.MOD_FOLLOWS_LAYOUT
                ? islands((x, z) -> Math.max(coast(x, z, 6.5, 8.5, 4.6, 0.9, 5), coast(x, z, 13, 4, 1.8, 0.3, 2))).mark((x, z) -> onSquare(x, z, 7.6)).forest(Plant.OAK, 0.14).draw()
                : scene().land((x, z) -> max(SEA - 3 + 2.0 * Diorama.noise(x * 0.5, z * 0.5, 61), peak(x, z, 5, 5, 6, 32), peak(x, z, 11.5, 9.5, 5, 24))).forest(Plant.SPRUCE, 0.17).draw();
            default -> scene().land(SettingPictures::hills).draw();
        };
    }

    // ---- Scenes ----

    private static Diorama scene() {
        return new Diorama(WIDTH, HEIGHT, BLOCKS);
    }

    private static int[] shape(int shape) {
        return switch (shape) {
            // Continents repeating in every direction, cut off at the edges.
            case WorldgenSetting.SHAPE_ENDLESS -> islands((x, z) -> {
                double land = -9;
                for (int row = 0; row < 4; row++) {
                    for (int i = 0; i < 4; i++) land = Math.max(land, coast(x, z, i * 5.6 + (row % 2) * 2.8 - 2, row * 5 + 0.6, 2, 0.35, i + row * 3));
                }
                return land;
            }).forest(Plant.OAK, 0.14).draw();
            // A planned square around the start, with Minecraft's own land going on outside.
            case WorldgenSetting.SHAPE_AREA -> islands((x, z) -> outside(x, z, 5) ? natural(x, z) : Math.max(coast(x, z, 6.4, 7, 2.4, 0.3, 6), coast(x, z, 10.8, 10.6, 1.4, 0.2, 2)))
                .mark((x, z) -> onSquare(x, z, 5)).fade((x, z) -> outside(x, z, 5)).forest(Plant.OAK, 0.14).draw();
            // One planned square and nothing but ocean around it.
            case WorldgenSetting.SHAPE_ISLAND_MAP -> islands((x, z) -> outside(x, z, 5) ? -9 : coast(x, z, 8, 8, 3.7, 0.5, 7))
                .mark((x, z) -> onSquare(x, z, 5)).forest(Plant.OAK, 0.14).draw();
            default -> islands(SettingPictures::natural).forest(Plant.OAK, 0.14).draw();
        };
    }

    private static int[] continents(int value) {
        int count = Math.max(0, Math.min(12, value));
        double radius = count <= 1 ? 5.2 : 4.9 / Math.sqrt(count) + 0.1;
        return islands((x, z) -> {
            double land = -9;
            for (int i = 0; i < count; i++) {
                double angle = i * 2.39996 + 0.6;
                double distance = count == 1 ? 0 : 7 * Math.sqrt((i + 0.5) / count);
                land = Math.max(land, coast(x, z, 8 + distance * Math.cos(angle), 8 + distance * Math.sin(angle), radius, radius * 0.12, i));
            }
            return land;
        }).forest(Plant.OAK, 0.14).draw();
    }

    /** The front is cut open, so the water shows how deep it is. */
    private static int[] oceanDepth(double t) {
        int surface = 34;
        double depth = 3 + t * 28;
        return scene().sea(surface).land((x, z) -> {
            double out = x - 4 + Math.sin(z * 0.7) * 0.6;
            if (out < 0) return surface + 3 + Math.min(4, -out);
            return Math.max(2, surface - depth * Math.min(1, out / 4.5) + 1.5 * Diorama.noise(x * 0.7, z * 0.7, 71));
        }).forest(Plant.OAK, 0.3).draw();
    }

    private static int[] rivers(int count, double half) {
        return scene().land((x, z) -> {
            double nearest = 99;
            for (int i = 0; i < count; i++) {
                // They run towards the viewer, so their banks do not hide them.
                double middle = ((i + 0.5) / count - 0.5) * 19 + 1.1 * Math.sin((x + z) * 0.42 + i * 1.7);
                nearest = Math.min(nearest, Math.abs((x - z) * 0.8 - middle) - half);
            }
            if (nearest < 0) return Math.max(FLOOR + 2, SEA - 2 + nearest * 1.5);
            // Low banks, or they would hide the water behind them.
            return SEA + 2 + Math.max(0, Math.min(2, nearest - 2.5));
        }).surface((x, z, height) -> Diorama.GRASS).forest(Plant.OAK, 0.08).draw();
    }

    private static int[] temperature(double t) {
        int grass = t < 0.5 ? Diorama.mix(COLD_GRASS, Diorama.GRASS, (t - 0.25) / 0.25) : Diorama.mix(Diorama.GRASS, DRY_GRASS, (t - 0.5) / 0.2);
        // Snow creeps in from the heights, sand from the low land.
        Diorama scene = scene().land((x, z) -> pond(x, z, hills(x, z) + 7 * Math.max(0, Diorama.noise(x * 0.28, z * 0.28, 81)))).surface((x, z, height) -> {
            if (height <= SEA) return -1;
            double wander = Diorama.noise(x * 0.5, z * 0.5, 82) * 0.1;
            if (t + wander < 0.3) return Diorama.SNOW;
            if (t + wander > 0.88) return RED_SAND;
            if (t + wander > 0.72) return Diorama.SAND - 1;
            return grass;
        });
        if (t < 0.25) scene.freeze();
        if (t < 0.38) scene.sky(0x8FA9C6, 0xE3EBF3).forest(Plant.SPRUCE, 0.25);
        else if (t < 0.62) scene.forest(Plant.OAK, 0.22);
        else if (t < 0.74) scene.sky(0x7DB2E8, 0xF3E6C0).forest(Plant.ACACIA, 0.3);
        else scene.sky(0x8DB4DC, 0xF8DDA2).forest(Plant.CACTUS, 0.3);
        int[] picture = scene.draw();
        if (t >= 0.5) scene.disc(80, 12, 5 + (t - 0.5) * 8, 0xFFE46B);
        if (t < 0.38) snowfall(scene, (int) Math.round((0.42 - t) * 90));
        return picture;
    }

    private static void snowfall(Diorama scene, int flakes) {
        for (int i = 0; i < flakes; i++) {
            int x = (int) (Diorama.hash(i, 1, 91) * WIDTH);
            int y = (int) (Diorama.hash(i, 2, 91) * HEIGHT);
            scene.set(x, y, Diorama.SNOW);
            scene.set(x + 1, y, Diorama.SNOW);
            scene.set(x, y + 1, Diorama.SNOW);
            scene.set(x + 1, y + 1, Diorama.SNOW);
        }
    }

    private static int[] humidity(double t) {
        int grass = t < 0.5 ? Diorama.mix(DRY_GRASS, Diorama.GRASS, (t - 0.2) / 0.3) : Diorama.mix(Diorama.GRASS, JUNGLE_GRASS, (t - 0.5) / 0.3);
        Diorama scene = scene().land((x, z) -> {
            double height = hills(x, z) + 5 * Math.max(0, Diorama.noise(x * 0.28, z * 0.28, 81));
            return t < 0.3 ? Math.max(SEA + 2, height) : pond(x, z, height);
        }).surface((x, z, height) -> height <= SEA ? -1 : t + Diorama.noise(x * 0.5, z * 0.5, 82) * 0.1 < 0.2 ? Diorama.SAND - 1 : grass);
        if (t < 0.2) scene.sky(0x8DB4DC, 0xF8DDA2).forest(Plant.BUSH, 0.3);
        else if (t < 0.38) scene.sky(0x7DB2E8, 0xF3E6C0).forest(Plant.ACACIA, 0.15 + t * 0.4);
        else if (t < 0.7) scene.forest(Plant.OAK, 0.12 + (t - 0.38));
        else scene.sky(0x5F7488, 0xAFC0CB).forest(Plant.JUNGLE, 0.35 + (t - 0.7) * 1.1);
        int[] picture = scene.draw();
        if (t < 0.38) scene.disc(80, 12, 7, 0xFFE46B);
        if (t >= 0.6) {
            int cloud = t < 0.7 ? 0xF4F7FA : 0xC7D0D8;
            rect(scene, 54, 6, 90, 14, cloud);
            rect(scene, 61, 2, 81, 6, cloud);
            rect(scene, 54, 12, 90, 14, Diorama.scale(cloud, 0.88));
            int drops = t < 0.7 ? 0 : (int) Math.round(8 + (t - 0.7) * 50);
            for (int i = 0; i < drops; i++) {
                int x = 56 + (int) (Diorama.hash(i, 1, 93) * 30);
                int y = 16 + (int) (Diorama.hash(i, 2, 93) * 30);
                rect(scene, x, y, x + 1, y + 4, 0x86B8F2);
            }
        }
        return picture;
    }

    private static void rect(Diorama scene, int x0, int y0, int x1, int y1, int color) {
        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) scene.set(x, y, color);
        }
    }

    /** Patches of different climates, each as wide as {@code width}. */
    private static int[] regions(double width) {
        int[] grounds = {Diorama.GRASS, Diorama.SAND - 1, Diorama.SNOW, JUNGLE_GRASS, DRY_GRASS, RED_SAND};
        Plant[] plants = {Plant.OAK, Plant.CACTUS, Plant.SPRUCE, Plant.JUNGLE, Plant.ACACIA, null};
        Diorama scene = scene().land(SettingPictures::hills).surface((x, z, height) -> grounds[region(x, z, width)]);
        for (int z = 1; z < BLOCKS; z += 2) {
            for (int x = 1; x < BLOCKS; x += 2) {
                double placeX = (x + 0.5) * 16 / BLOCKS;
                double placeZ = (z + 0.5) * 16 / BLOCKS;
                Plant plant = plants[region(placeX, placeZ, width)];
                if (plant != null && Diorama.hash(x, z, 95) < 0.28) scene.plant(plant, placeX, placeZ);
            }
        }
        return scene.draw();
    }

    /** Which region's middle is nearest. */
    private static int region(double x, double z, double width) {
        double best = 1e9;
        int found = 0;
        for (int row = -2; row <= 10; row++) {
            for (int i = -2; i <= 10; i++) {
                double middleX = 8 + (i - 4 + 0.7 * (Diorama.hash(i, row, 96) - 0.5)) * width;
                double middleZ = 8 + (row - 4 + 0.7 * (Diorama.hash(i, row, 97) - 0.5)) * width;
                double distance = (x - middleX) * (x - middleX) + (z - middleZ) * (z - middleZ);
                if (distance < best) {
                    best = distance;
                    found = Math.floorMod(i * 2 + row * 3 + 4, 6);
                }
            }
        }
        return found;
    }

    // ---- Shapes of land ----

    /** Land and sea from how far inland a place is; below 0 is water. */
    private static Diorama islands(Diorama.Height inland) {
        return scene().land((x, z) -> {
            double distance = inland.at(x, z);
            if (distance < 0) return Math.max(FLOOR, SEA - 2 + distance * 2.2);
            if (distance < 0.55) return SEA;
            return SEA + 2 + Math.min(7, distance * 1.7) + 1.5 * Diorama.noise(x * 0.7, z * 0.7, 2);
        });
    }

    /** How far inside a round piece of land a place is; {@code rough} is how far its coast wanders. */
    private static double coast(double x, double z, double middleX, double middleZ, double radius, double rough, int seed) {
        double dx = x - middleX;
        double dz = z - middleZ;
        double angle = Math.atan2(dz, dx);
        return radius + rough * (0.6 * Math.sin(5 * angle + seed) + 0.4 * Math.sin(9 * angle + seed * 2.3 + 1)) - Math.hypot(dx, dz);
    }

    /** Minecraft's unplanned mix of land and ocean. */
    private static double natural(double x, double z) {
        return Math.sin(x * 0.8 + 0.5) + Math.sin(z * 0.65 + 2.0) + 0.8 * Math.sin((x - z) * 0.45 + 1) + 0.6 * Math.sin((x + z) * 0.9) + 0.2;
    }

    private static boolean onSquare(double x, double z, double half) {
        double distance = Math.max(Math.abs(x - 8), Math.abs(z - 8));
        return distance <= half && distance > half - 16.0 / BLOCKS;
    }

    private static boolean outside(double x, double z, double half) {
        return Math.max(Math.abs(x - 8), Math.abs(z - 8)) > half;
    }

    private static double hills(double x, double z) {
        return LAND + 2 + 2.6 * Diorama.noise(x * 0.35, z * 0.35, 51);
    }

    private static double pond(double x, double z, double height) {
        double inside = coast(x, z, 11, 11.6, 2.4, 0.4, 3);
        if (inside > 0) return SEA - 2 - inside;
        return Math.max(SEA, Math.min(height, SEA - inside * 4));
    }

    private static double peak(double x, double z, double middleX, double middleZ, double radius, double height) {
        double slope = 1 - Math.hypot(x - middleX, z - middleZ) / radius;
        return slope <= 0 ? 0 : LAND + height * slope * (0.92 + 0.22 * Diorama.noise(x * 0.9, z * 0.9, 53));
    }

    private static double ridge(double x, double z, double x0, double z0, double x1, double z1, double width, double height) {
        double dx = x1 - x0;
        double dz = z1 - z0;
        double along = Math.max(0, Math.min(1, ((x - x0) * dx + (z - z0) * dz) / Math.max(1e-9, dx * dx + dz * dz)));
        double slope = 1 - Math.hypot(x - x0 - along * dx, z - z0 - along * dz) / (width * 1.5);
        double crest = 0.85 + 0.25 * Diorama.noise(along * Math.hypot(dx, dz) * 0.8, 0, 54);
        return Math.max(hills(x, z), slope <= 0 ? 0 : LAND + height * crest * Math.min(1, slope * 1.15));
    }

    private static double plateau(double inside) {
        return Math.max(0, Math.min(1, inside / 0.9 + 0.3));
    }

    private static double max(double... values) {
        double max = values[0];
        for (double value : values) max = Math.max(max, value);
        return max;
    }
}
