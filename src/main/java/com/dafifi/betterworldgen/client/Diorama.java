package com.dafifi.betterworldgen.client;

import java.util.Arrays;

/**
 * A tiny piece of land cut out of the world and seen from above at an angle, drawn block by block.
 *
 * <p>The land is a grid of columns, each with a height and a surface. Heights are in picture pixels above the bottom of
 * the cut-out; water fills everything below {@link #SEA}. Nothing in here needs Minecraft, and nothing is random, so a
 * scene always looks the same.
 */
final class Diorama {
    static final int SEA = 10;

    static final int GRASS = 0x6DB043;
    static final int SAND = 0xE9DBA0;
    static final int STONE = 0x93969B;
    static final int SNOW = 0xF6FAFF;
    static final int ICE = 0xA9CDF5;
    private static final int DIRT = 0x8A5F3C;
    private static final int BEDROCK = 0x74777D;
    private static final int SHALLOW = 0x4F9BEA;
    private static final int DEEP = 0x1D4699;

    /** Half the width of a block's top; a top is twice as wide as it is high. */
    private static final int HALF = 2;

    enum Plant { OAK, SPRUCE, JUNGLE, ACACIA, CACTUS, BUSH }

    final int width;
    final int height;
    /** Blocks along each side of the land. */
    final int blocks;
    private final double[] heights;
    private final int[] surfaces;
    private final Plant[] plants;
    private final boolean[] marked;
    private final boolean[] faded;
    private final int[] pixels;
    private int skyTop = 0x5D9FE8;
    private int skyBottom = 0xC4DFF8;
    private boolean clear;
    private boolean frozen;
    private int sea = SEA;

    Diorama(int width, int height, int blocks) {
        this.width = width;
        this.height = height;
        this.blocks = blocks;
        this.heights = new double[blocks * blocks];
        this.surfaces = new int[blocks * blocks];
        this.plants = new Plant[blocks * blocks];
        this.marked = new boolean[blocks * blocks];
        this.faded = new boolean[blocks * blocks];
        this.pixels = new int[width * height];
    }

    interface Height {
        /** Height of a column; x and z run from 0 to 16 whatever the number of blocks. */
        double at(double x, double z);
    }

    interface Surface {
        /** Color of a column's top, or -1 for the usual one at this height. */
        int at(double x, double z, double height);
    }

    interface Where {
        boolean at(double x, double z);
    }

    /** Where the middle of a block is, from 0 to 16. */
    double place(int block) {
        return (block + 0.5) * 16.0 / this.blocks;
    }

    Diorama sky(int top, int bottom) {
        this.skyTop = top;
        this.skyBottom = bottom;
        return this;
    }

    /** Leaves everything around the land see-through. */
    Diorama noSky() {
        this.clear = true;
        return this;
    }

    /** Sets how high the water stands; call it before {@link #land}. */
    Diorama sea(int level) {
        this.sea = level;
        return this;
    }

    /** Covers the water with ice. */
    Diorama freeze() {
        this.frozen = true;
        return this;
    }

    /** Sets the land. Without other surfaces it is sand at the water, then grass, rock and snow. */
    Diorama land(Height height) {
        for (int i = 0; i < this.heights.length; i++) {
            // Whole blocks: two pixels each.
            this.heights[i] = Math.max(2, Math.round(height.at(place(i % this.blocks), place(i / this.blocks)) / 2.0) * 2);
            this.surfaces[i] = usualSurface(this.heights[i], noise(i % this.blocks * 0.9, i / this.blocks * 0.9, 5));
        }
        return this;
    }

    private int usualSurface(double height, double noise) {
        if (height <= this.sea + 1) return SAND;
        height -= this.sea - SEA;
        if (height > 30 + noise * 3) return SNOW;
        if (height > 22 + noise * 3) return STONE;
        return GRASS;
    }

    Diorama surface(Surface surface) {
        for (int i = 0; i < this.surfaces.length; i++) {
            int color = surface.at(place(i % this.blocks), place(i / this.blocks), this.heights[i]);
            if (color >= 0) this.surfaces[i] = color;
        }
        return this;
    }

    /** Draws a white line on the columns, as on a map. */
    Diorama mark(Where where) {
        for (int i = 0; i < this.marked.length; i++) this.marked[i] = where.at(place(i % this.blocks), place(i / this.blocks));
        return this;
    }

    /** Greys out columns that are not what the picture is about. */
    Diorama fade(Where where) {
        for (int i = 0; i < this.faded.length; i++) this.faded[i] = where.at(place(i % this.blocks), place(i / this.blocks));
        return this;
    }

    /** Puts a plant on a column if it is dry land that is not too high. */
    Diorama plant(Plant plant, double x, double z) {
        int i = clampBlock(z) * this.blocks + clampBlock(x);
        if (this.heights[i] > this.sea + 1 && this.heights[i] <= this.sea + 14 && !this.marked[i]) this.plants[i] = plant;
        return this;
    }

    /** Scatters plants over the grass; {@code density} 0 to 1 is how much of it they may take. */
    Diorama forest(Plant plant, double density) {
        for (int z = 1; z < this.blocks; z += 2) {
            for (int x = 1; x < this.blocks; x += 2) {
                if (hash(x, z, 11) >= density) continue;
                int column = Math.min(this.blocks - 1, x + (hash(x, z, 12) > 0.5 ? 1 : 0));
                if (this.surfaces[z * this.blocks + column] != STONE && this.surfaces[z * this.blocks + column] != SAND) this.plant(plant, place(column), place(z));
            }
        }
        return this;
    }

    private int clampBlock(double place) {
        return Math.max(0, Math.min(this.blocks - 1, (int) Math.floor(place * this.blocks / 16.0)));
    }

    // ---- Drawing ----

    /** The finished picture as ARGB pixels. */
    int[] draw() {
        if (!this.clear) {
            for (int y = 0; y < this.height; y++) {
                int color = mix(this.skyTop, this.skyBottom, y / (double) (this.height - 1));
                Arrays.fill(this.pixels, y * this.width, (y + 1) * this.width, 0xFF000000 | color);
            }
        }
        // From the back corner to the front one, so that nearer blocks cover the ones behind them.
        for (int row = 0; row <= 2 * (this.blocks - 1); row++) {
            for (int z = Math.max(0, row - this.blocks + 1); z <= Math.min(row, this.blocks - 1); z++) this.column(row - z, z);
        }
        return this.pixels;
    }

    /** A sun, a cloud or anything else in the sky can be drawn onto this once the land is there. */
    void disc(double centerX, double centerY, double radius, int color) {
        for (int y = 0; y < this.height; y++) {
            for (int x = 0; x < this.width; x++) {
                double dx = x + 0.5 - centerX;
                double dy = y + 0.5 - centerY;
                if (dx * dx + dy * dy <= radius * radius) this.set(x, y, color);
            }
        }
    }

    void set(int x, int y, int color) {
        if (x >= 0 && x < this.width && y >= 0 && y < this.height) this.pixels[y * this.width + x] = 0xFF000000 | color;
    }

    private double heightAt(int x, int z) {
        return this.heights[Math.max(0, Math.min(this.blocks - 1, z)) * this.blocks + Math.max(0, Math.min(this.blocks - 1, x))];
    }

    private void column(int x, int z) {
        int i = z * this.blocks + x;
        int height = (int) this.heights[i];
        boolean water = height < this.sea;
        int top = water ? this.sea - 1 : height;
        int centerX = this.width / 2 + (x - z) * HALF;
        // The front corner of the land stands at the bottom of the picture.
        int groundY = this.height - 4 - (2 * (this.blocks - 1) - x - z) * HALF / 2;
        boolean frontLeft = z == this.blocks - 1;
        boolean frontRight = x == this.blocks - 1;

        int surface;
        double light;
        if (water) {
            double depth = Math.min(1.0, (this.sea - height) / 9.0);
            surface = this.frozen ? mix(ICE, 0x7FA9E0, depth) : mix(SHALLOW, DEEP, depth);
            light = hash(x, z, 3) > 0.93 ? 1.18 : 1.0;
        } else {
            surface = this.surfaces[i];
            light = 0.95 + 0.1 * hash(x, z, 1);
        }
        light *= this.shadow(x, z, top);
        if (this.marked[i]) {
            surface = 0xFFFFFF;
            light = 1.0;
        }

        // The sides first, then the top over their upper edge.
        int bottom = groundY + HALF;
        int neighbourLeft = frontLeft ? 0 : (int) Math.max(this.sea - 1, this.heightAt(x, z + 1));
        int neighbourRight = frontRight ? 0 : (int) Math.max(this.sea - 1, this.heightAt(x + 1, z));
        for (int dx = -HALF; dx < HALF; dx++) {
            boolean left = dx < 0;
            int edge = left ? (dx + HALF) / 2 : (HALF - 1 - dx) / 2;
            int from = left ? neighbourLeft : neighbourRight;
            for (int level = from; level < top; level++) {
                int y = bottom - HALF / 2 + edge - level;
                int color = this.side(x, z, height, level, top, surface);
                this.put(i, centerX + dx, y, color, left ? 0.82 : 0.6);
            }
        }
        for (int dy = 0; dy < HALF; dy++) {
            int inset = dy < HALF / 2 ? HALF / 2 - dy - 1 : dy - HALF / 2;
            for (int dx = -HALF + inset; dx < HALF - inset; dx++) this.put(i, centerX + dx, groundY + dy - top + 1, surface, light);
        }
        if (this.plants[i] != null) this.plant(i, centerX, groundY + 1 - top);
    }

    /** What the cut through a column shows at a level. */
    private int side(int x, int z, int height, int level, int top, int surface) {
        if (level >= height) return this.frozen && level >= top - 2 ? ICE : mix(0x3A78DA, 0x12306F, (this.sea - level) / 22.0);
        int below = height - 1 - level;
        boolean rock = surface == STONE || surface == SNOW;
        if (below < 2) return rock && surface == SNOW && below >= 1 ? STONE : surface;
        if (surface == SAND && below < 4) return 0xD3C083;
        if (!rock && below < 7) return hash(x, z * 31 + level / 2, 7) > 0.8 ? 0x7A5233 : DIRT;
        return hash(x + level / 2 * 17, z, 8) > 0.75 ? 0x63666C : BEDROCK;
    }

    private void put(int column, int x, int y, int color, double light) {
        int lit = scale(color, light);
        if (this.faded[column]) {
            int grey = (((lit >> 16) & 0xFF) * 3 + ((lit >> 8) & 0xFF) * 5 + (lit & 0xFF) * 2) / 10;
            lit = mix(lit, mix(grey * 0x010101, 0x2E3F5C, 0.5), 0.6);
        }
        this.set(x, y, lit);
    }

    /** The sun is low on the left: higher land there darkens what is behind it. */
    private double shadow(int x, int z, int top) {
        for (int step = 1; step <= 8; step++) {
            if (x - step < 0) break;
            if (this.heightAt(x - step, z) > top + step * 2.2) return 0.74;
        }
        return 1.0;
    }

    private void plant(int column, int centerX, int baseY) {
        String[] rows = switch (this.plants[column]) {
            case OAK -> OAK;
            case SPRUCE -> SPRUCE;
            case JUNGLE -> JUNGLE;
            case ACACIA -> ACACIA;
            case CACTUS -> CACTUS;
            case BUSH -> BUSH;
        };
        int left = centerX - rows[0].length() / 2;
        int top = baseY - rows.length + 1;
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < rows[y].length(); x++) {
                int color = plantColor(rows[y].charAt(x), this.surfaces[column] == SNOW);
                if (color >= 0) this.put(column, left + x, top + y, color, 1.0);
            }
        }
    }

    private static int plantColor(char key, boolean snowy) {
        return switch (key) {
            case 'G' -> 0x4F9A35;
            case 'g' -> 0x3A7A29;
            case 'd' -> 0x2A5C20;
            case 'S' -> snowy ? SNOW : 0x3F7A54;
            case 's' -> 0x2F6143;
            case 'e' -> 0x214A33;
            case 'J' -> 0x3BA12F;
            case 'j' -> 0x297D24;
            case 'k' -> 0x1C5B1B;
            case 'A' -> 0x8FA83A;
            case 'a' -> 0x6F862C;
            case 'C' -> 0x58A046;
            case 'c' -> 0x3C7A33;
            case 'T' -> 0x7A5230;
            case 't' -> 0x5B3B20;
            case 'B' -> 0x94683A;
            default -> -1;
        };
    }

    private static final String[] OAK = {
        "  GGG  ",
        " GGGgg ",
        "GGGgggd",
        "GGggggd",
        " ggddd ",
        "   T   ",
        "   t   ",
    };
    private static final String[] SPRUCE = {
        "   S   ",
        "  Sse  ",
        "  Sse  ",
        " SSsse ",
        "  Sse  ",
        " SSsse ",
        "SSSssee",
        "   t   ",
    };
    private static final String[] JUNGLE = {
        "  JJJJ  ",
        "JJJJJjjj",
        "JJJjjjjk",
        " jjjjkk ",
        "  jTtk  ",
        "   Tt k ",
        " j Tt   ",
        "   Tt   ",
    };
    private static final String[] ACACIA = {
        "  AAAAA  ",
        "AAAAaaaaa",
        "  aaaa   ",
        "   T  T  ",
        "    TT   ",
        "    T    ",
    };
    private static final String[] CACTUS = {
        "  C  ",
        "C Cc ",
        "C CcC",
        "CCCcC",
        "  CcC",
        "  Cc ",
        "  Cc ",
    };
    private static final String[] BUSH = {
        "B   B",
        " B B ",
        "B BB ",
        " BB  ",
    };

    // ---- Helpers ----

    /** A fixed "random" number 0 to 1 for a place. */
    static double hash(int x, int z, int seed) {
        int h = x * 374761393 + z * 668265263 + seed * 1274126177;
        h = (h ^ h >>> 13) * 1103515245;
        h ^= h >>> 16;
        return (h & 0xFFFF) / 65536.0;
    }

    /** Smooth hills from -1 to 1, about one hill per unit. */
    static double noise(double x, double z, int seed) {
        int x0 = (int) Math.floor(x);
        int z0 = (int) Math.floor(z);
        double fx = x - x0;
        double fz = z - z0;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        double near = hash(x0, z0, seed) + (hash(x0 + 1, z0, seed) - hash(x0, z0, seed)) * fx;
        double far = hash(x0, z0 + 1, seed) + (hash(x0 + 1, z0 + 1, seed) - hash(x0, z0 + 1, seed)) * fx;
        return (near + (far - near) * fz) * 2 - 1;
    }

    static int mix(int from, int to, double part) {
        part = Math.max(0, Math.min(1, part));
        int r = (int) Math.round(((from >> 16) & 0xFF) + (((to >> 16) & 0xFF) - ((from >> 16) & 0xFF)) * part);
        int g = (int) Math.round(((from >> 8) & 0xFF) + (((to >> 8) & 0xFF) - ((from >> 8) & 0xFF)) * part);
        int b = (int) Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * part);
        return r << 16 | g << 8 | b;
    }

    static int scale(int color, double light) {
        int r = (int) Math.min(255, ((color >> 16) & 0xFF) * light);
        int g = (int) Math.min(255, ((color >> 8) & 0xFF) * light);
        int b = (int) Math.min(255, (color & 0xFF) * light);
        return r << 16 | g << 8 | b;
    }
}
